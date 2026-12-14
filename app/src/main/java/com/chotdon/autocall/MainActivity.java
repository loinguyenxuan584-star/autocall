package com.chotdon.autocall;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private TextView statusView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        statusView = new TextView(this);
        statusView.setGravity(Gravity.CENTER);
        statusView.setTextSize(18f);
        statusView.setBackgroundColor(Color.parseColor("#121216"));
        statusView.setTextColor(Color.parseColor("#4ADE80"));
        setContentView(statusView);

        checkAndStart();
    }

    private void checkAndStart() {
        List<String> need = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.CALL_PHONE);
        }
        if (Build.VERSION.SDK_INT >= 33 &&
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!need.isEmpty()) {
            statusView.setText("Vui lòng cấp quyền Điện thoại...");
            requestPermissions(need.toArray(new String[0]), 100);
            return;
        }
        startCallService();
    }

    private void startCallService() {
        Intent svc = new Intent(this, CallService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(svc);
        } else {
            startService(svc);
        }
        statusView.setText("AutoCall USB :55888\nĐANG CHẠY SẴN SÀNG");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            startCallService();
        } else {
            statusView.setText("Thiếu quyền CALL_PHONE - không thể quay số");
        }
    }
}
