package com.chotdon.autocall;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.telecom.TelecomManager;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

public class CallService extends Service {
    private static final int PORT = 55888;
    private static final String CHANNEL_ID = "autocall_usb";
    private volatile boolean running = true;
    private ServerSocket serverSocket;
    private TelecomManager telecom;

    @Override
    public void onCreate() {
        super.onCreate();
        telecom = (TelecomManager) getSystemService(Context.TELECOM_SERVICE);
        startForegroundNotification();

        Thread t = new Thread(this::listenLoop, "AutoCallTcp");
        t.setPriority(Thread.MAX_PRIORITY);
        t.start();
    }

    private void startForegroundNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "AutoCall USB", NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(ch);
        }
        Notification.Builder b = (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);
        b.setContentTitle("AutoCall USB đang chạy")
         .setContentText("Cổng 55888 sẵn sàng quay số")
         .setSmallIcon(android.R.drawable.sym_action_call);
        startForeground(1, b.build());
    }

    private void listenLoop() {
        try {
            serverSocket = new ServerSocket(PORT, 4, InetAddress.getByName("127.0.0.1"));
            while (running) {
                Socket client = serverSocket.accept();
                client.setTcpNoDelay(true);
                handleClient(client);
            }
        } catch (Exception ignored) {}
    }

    private void handleClient(Socket client) {
        try (Socket s = client;
             BufferedReader br = new BufferedReader(new InputStreamReader(s.getInputStream()))) {
            String line;
            while (running && (line = br.readLine()) != null) {
                String num = line.trim();
                if (isValidPhone(num)) {
                    placeCallNow(num);
                }
            }
        } catch (Exception ignored) {}
    }

    private boolean isValidPhone(String s) {
        int n = s.length();
        if (n < 8 || n > 15) return false;
        for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') return false;
        }
        return true;
    }

    private void placeCallNow(String num) {
        if (telecom == null) return;
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return;
        try {
            telecom.placeCall(Uri.fromParts("tel", num, null), null);
        } catch (Exception ignored) {}
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        try { if (serverSocket != null) serverSocket.close(); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
