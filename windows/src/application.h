#pragma once

#include <wx/wx.h>

#include "gui/window.h"
#include "net/server.h"
#include "rtsp/manager.h"
#include "virtualcamera.h"
#include "rtsp/streamoptions.h"
#include "snapshotmanager.h"
#include "platform/adbmanager.h"
#include <atomic>
#include <condition_variable>
#include <mutex>
#include <thread>

class Application : public wxApp, public Server::ConnectionListener
{
public:
	Application();

	virtual bool OnInit();
	
	virtual void OnDeviceConnected(DeviceDescriptor& descriptor) override;
	virtual void OnDeviceDisconnected(DeviceDescriptor& descriptor) override;
	virtual void OnDeviceErrorReported(DeviceDescriptor& descriptor, const Connection::ErrorReport& error) override;

private:
	Window* mainWindow = nullptr;

	StreamOptions::Registry stateRegistry;

	std::unique_ptr<Server> server;
	std::unique_ptr<RTSP::Manager> rtspManager;
	std::unique_ptr<VirtualCameraSink> virtualCamera;
	SnapshotManager snapshotManager;
	std::unique_ptr<AdbDeviceManager> adbManager;
	std::thread adbWorker;
	std::string selectedAdbSerial;
	std::atomic_bool stopAdbWorker{false};
	std::atomic_bool deviceConnected{false};
	std::condition_variable adbWake;
	std::mutex adbWakeMutex;
	std::string preferredDeviceName;

	StreamOptions& GetCurrentDeviceStreamOptions();
	void BindEventListeners();

	void UpdateAvailableDevices() const;

	void OnSourceChanged(wxEvent& event);

	void ShowAdjustmentsDialog(wxCommandEvent& event);
	void ShowStreamConfigDialog(wxCommandEvent& event);
	
	void OnMenuEvent(wxCommandEvent& event);
	void OnWindowCloseEvent(wxCloseEvent& event);

	void EnsureStateInitialized(std::string name, const DeviceDescriptor& descriptor);
	void PersistDeviceStates();
	void StartAdbDiscovery();
};
