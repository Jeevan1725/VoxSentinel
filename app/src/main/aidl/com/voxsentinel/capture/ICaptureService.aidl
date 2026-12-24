package com.voxsentinel.capture;

interface ICaptureService {
    String startCapture(String token, int source, int sampleRate);
    void stopCapture();
    String getStatus();

    void destroy();
}
