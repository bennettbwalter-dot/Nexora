#include "net/server.h"

#include "logger.h"
#include "net/serializer.h"

#include <array>
#include <bcrypt.h>
#include <iomanip>
#include <optional>
#include <sstream>

#pragma comment(lib, "bcrypt.lib")

namespace
{
	constexpr std::string_view PairingPrefix = "PAIR";
	constexpr size_t PairingTokenLength = 32;

	bool IsPrivatePeer(const asio::ip::address& address)
	{
		if (address.is_loopback()) return true;
		if (!address.is_v4()) return address.is_v6() && address.to_v6().is_link_local();
		const auto bytes = address.to_v4().to_bytes();
		return bytes[0] == 10
			|| (bytes[0] == 172 && bytes[1] >= 16 && bytes[1] <= 31)
			|| (bytes[0] == 192 && bytes[1] == 168)
			|| (bytes[0] == 169 && bytes[1] == 254);
	}
}

Server::Server(int port, ConnectionListener& connectionListener) :
	port(port),
	connectionListener(connectionListener),
	acceptor(context),
	pairingToken(GeneratePairingToken())
{
	try {
		tcp::endpoint endpoint(tcp::v4(), port);
		acceptor.open(endpoint.protocol());

		acceptor.set_option(tcp::acceptor::reuse_address(true));

		acceptor.bind(endpoint);
		acceptor.listen();

		logger << "[SERVER] Initialized on port " << port << std::endl;
		
	}
	catch(std::exception& e)
	{
		logger << "[SERVER] CRITICAL INIT ERROR: " << e.what() << std::endl;
		throw;
	}
}

std::string Server::GeneratePairingToken()
{
	std::array<unsigned char, 16> bytes{};
	if (BCryptGenRandom(nullptr, bytes.data(), static_cast<ULONG>(bytes.size()), BCRYPT_USE_SYSTEM_PREFERRED_RNG) != 0)
		throw std::runtime_error("Could not generate a Wi-Fi pairing token");
	std::ostringstream token;
	token << std::hex << std::setfill('0');
	for (const auto byte : bytes) token << std::setw(2) << static_cast<int>(byte);
	return token.str();
}

std::string Server::GetPairingToken() const
{
	std::scoped_lock lock(pairingMutex);
	return pairingToken;
}

bool Server::AuthenticatePeer(tcp::socket& socket)
{
	const auto peer = socket.remote_endpoint().address();
	if (!IsPrivatePeer(peer))
	{
		logger << "[SERVER] Rejected non-local peer " << peer << std::endl;
		return false;
	}
	if (peer.is_loopback()) return true; // USB/ADB transport.

	std::array<char, PairingPrefix.size() + PairingTokenLength> frame{};
	asio::read(socket, asio::buffer(frame));
	const std::string prefix(frame.data(), PairingPrefix.size());
	const std::string supplied(frame.data() + PairingPrefix.size(), PairingTokenLength);
	std::scoped_lock lock(pairingMutex);
	if (prefix != PairingPrefix || supplied != pairingToken)
	{
		logger << "[SERVER] Rejected local peer with an invalid pairing token" << std::endl;
		return false;
	}
	pairingToken = GeneratePairingToken(); // One successful Wi-Fi connection per QR code.
	return true;
}

Server::HostInfo Server::GetHostInfo()
{
	std::string name = asio::ip::host_name();
	std::string ip_str = "127.0.0.1"; // Default fallback

	try {
		// Get the active network adapter by creating a dummy UDP connection 
		// and let the OS determine what network adapter will be used
		udp::resolver resolver(context);
		udp::socket socket(context);

		// This might throw if there is NO network adapter enabled
		socket.connect(udp::endpoint(asio::ip::make_address("8.8.8.8"), 80));
		ip_str = socket.local_endpoint().address().to_string();
		socket.close();
	}
	catch (std::exception& e) 
	{
		logger << "[SERVER] Warning: Could not detect local IP (" << e.what() << "). Defaulting to localhost.\n";
	}

	return { name, ip_str, std::to_string(port) };
}

void Server::Send(int id, const unsigned char* bytes, size_t size) const
{
	if (id >= 0 && id < connections.size())
	{
		connections[id]->Send(bytes, size);
	}
}

void Server::Start()
{
	if (!acceptor.is_open()) 
	{
		logger << "[SERVER] Cannot start: Acceptor is not open.\n";
		return;
	}

	try
	{
		TCPDoAccept();

		thread = std::thread([this]() {
			while (true)
			{
				try {
					context.run();
					break;
				}
				catch (std::exception& e) {
					logger << "[SERVER] CRITICAL EXCEPTION in IO Thread: " << e.what() << std::endl;
				}
				catch (...) {
					logger << "[SERVER] Unknown exception in IO Thread.\n";
				}
			}
		});
		
		logger << "[SERVER] Started" << std::endl;
	}
	catch (std::exception e)
	{
		logger << "[SERVER] Start failed: " << e.what() << "\n";
	}
}

void Server::Close()
{
	logger << "[SERVER] Closing...\n";

	asio::error_code ec;
	acceptor.close(ec);
	if (ec) logger << "[SERVER] Error closing acceptor: " << ec.message() << "\n";
	
	for (std::shared_ptr<Connection> conn : connections)
	{
		conn->Close(true);
	}

	context.stop();

	if (thread.joinable())
	{
		thread.join();
	}

	logger << "[SERVER] Closed.\n";

}

void Server::TCPDoAccept()
{
	acceptor.async_accept([&, this](asio::error_code ec, tcp::socket socket) {
		if (!ec)
		{
			logger << "[SERVER] Device connected." << socket.remote_endpoint() << std::endl;
			try
			{
				if (!AuthenticatePeer(socket))
				{
					asio::error_code closeError;
					socket.close(closeError);
					if (acceptor.is_open()) TCPDoAccept();
					return;
				}
			}
			catch (const std::exception& e)
			{
				logger << "[SERVER] Pairing handshake failed: " << e.what() << std::endl;
				asio::error_code closeError;
				socket.close(closeError);
				if (acceptor.is_open()) TCPDoAccept();
				return;
			}

			// Read the only message sent by the client (the device descriptor)
			// We need to read this here because the connection listener
			// needs all the data sent by the client (trough GetConnectedDevicesInfo)
			// otherwise the connection would need to be passed to the connection
			std::array<uint8_t, 64 * 1024> buffer{};
			size_t size = 0;
			std::optional<DeviceDescriptor> descriptor;
			while (!descriptor && size < buffer.size())
			{
				try
				{
					size += socket.read_some(asio::buffer(buffer.data() + size, buffer.size() - size));
					descriptor.emplace(Serializer::DeserializeDeviceDescriptor(buffer.data(), size));
				}
				catch (const Serializer::IncompletePacket&)
				{
					continue;
				}
				catch (const std::exception& e)
				{
					logger << "[SERVER] Rejected incompatible or malformed device descriptor: "
						<< e.what() << " (" << size << " bytes received)" << std::endl;
					break;
				}
			}

			if (!descriptor)
			{
				asio::error_code closeError;
				socket.close(closeError);
			}

			if (descriptor)
			{
				auto conn = std::make_shared<Connection>(
					std::move(socket),
					*descriptor,
					std::bind(&Server::OnConnectionDisconnected, this, std::placeholders::_1),
					std::bind(&Server::OnConnectionReportingError, this, std::placeholders::_1, std::placeholders::_2, std::placeholders::_3)
				);
				connections.push_back(std::move(conn));

				connectionListener.OnDeviceConnected(*descriptor);
			}
		}
		else if (ec != asio::error::operation_aborted)
		{
			logger << "[SERVER] Accept Error: " << ec.message() << std::endl;
		}

		if (acceptor.is_open()) {
			TCPDoAccept();
		}
	});
}

void Server::OnConnectionDisconnected(std::shared_ptr<Connection> connection)
{
	logger << "[SERVER] Device disconnected: " << connection->descriptor.name() << std::endl;

	connections.erase(std::remove(connections.begin(), connections.end(), connection), connections.end());
	connectionListener.OnDeviceDisconnected(connection->descriptor);
}

void Server::OnConnectionReportingError(std::shared_ptr<Connection> connection, const uint8_t* bytes, size_t size)
{
	try
	{
		auto report = Serializer::DeserializeErrorReport(bytes, size);
		connectionListener.OnDeviceErrorReported(connection->descriptor, report);
	}
	catch (const std::exception& e)
	{
		logger << "[SERVER] Ignored malformed error report: " << e.what() << std::endl;
	}
}
