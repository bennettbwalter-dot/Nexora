#include "gui/qrconview.h"

QrconView::QrconView(std::string name, std::string address, std::string port, std::string pairingToken, wxSize displaySize) : wxDialog(nullptr, wxID_ANY, "Pair over local Wi-Fi")
{
	auto sizer = new wxBoxSizer(wxVERTICAL);
	auto wrapper = new wxBoxSizer(wxVERTICAL);

	auto qrcode = GenerateQRCode("magiccam://" + address + ":" + port + "?token=" + pairingToken);
	auto image = GenerateImageFromQR(qrcode);

	wxStaticBitmap* canvas = new wxStaticBitmap(this, wxID_ANY,
		wxBitmap(image.Scale(displaySize.GetWidth(), displaySize.GetHeight())));

	wrapper->Add(new wxStaticText(this, wxID_ANY, "Scan once with MagicCam to pair on this local network"), 0, wxALIGN_CENTER | wxTOP, FromDIP(30));
	wrapper->Add(canvas, 0, wxALIGN_CENTER | wxALL, FromDIP(15));
	wrapper->Add(new wxStaticText(this, wxID_ANY, wxString::FromUTF8(name)), 0, wxALIGN_CENTER | wxBOTTOM, FromDIP(2));
	wrapper->Add(new wxStaticText(this, wxID_ANY, "Address: " + wxString::FromUTF8(address)), 0, wxALIGN_CENTER);
	wrapper->Add(new wxStaticText(this, wxID_ANY, "Port: " + wxString::FromUTF8(port)), 0, wxALIGN_CENTER | wxBOTTOM, FromDIP(30));
	wrapper->Add(new wxStaticText(this, wxID_ANY, "The pairing code expires after one successful connection."), 0, wxALIGN_CENTER | wxBOTTOM, FromDIP(15));

	sizer->Add(wrapper, 1, wxALIGN_CENTER | wxLEFT | wxRIGHT, FromDIP(50));

	this->SetSizerAndFit(sizer);
}

qrcodegen::QrCode QrconView::GenerateQRCode(std::string data)
{
	return qrcodegen::QrCode::encodeText(data.c_str(), qrcodegen::QrCode::Ecc::MEDIUM);
}

wxImage QrconView::GenerateImageFromQR(const qrcodegen::QrCode& qrcode)
{
	auto size = qrcode.getSize();

	unsigned char* bytes = new unsigned char[size * size * 3];

	for (int y = 0; y < size; y++)
	{
		for (int x = 0; x < size; x++)
		{
			unsigned char value = qrcode.getModule(x, y) ? 0 : 255;
			bytes[(y * size + x) * 3] = value;
			bytes[(y * size + x) * 3 + 1] = value;
			bytes[(y * size + x) * 3 + 2] = value;
		}
	}

	return wxImage(wxSize(size, size), bytes);
}
