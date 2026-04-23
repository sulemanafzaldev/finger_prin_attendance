package com.example.fingerprint.ui.regsiter;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.fingerprint.R;
import com.example.fingerprint.databinding.ActivityRegisterBinding;
import com.example.fingerprint.utils.LocaleHelper;
import com.example.fingerprint.utils.MainViewModel;
import com.fingerprint.driver.FingerApiFactory;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class RegisterActivity extends AppCompatActivity {

    private static final String ACTION_USB_PERMISSION = "com.android.example.USB_PERMISSION";

    private MainViewModel mMainViewModel;
    private RegisterViewModel registerViewModel;
    private Dialog fingerDialog;
    private USBReceiver mUsbReceiver;

    private ActivityRegisterBinding binding;

    private enum FlowState {IDLE, SEARCHING, ENROLLING}

    private FlowState state = FlowState.IDLE;
    private boolean blockEnroll = false;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        initViews();
        initViewModels();
        setupObservers();

        binding.imgBack.setOnClickListener(v -> onBackPressed());
        binding.btnCaptureAndSave.setOnClickListener(v -> onCaptureClicked());
    }

    private void initViews() {
        // All views now come from binding (NO findViewById)
    }

    private void initViewModels() {
        registerViewModel = new ViewModelProvider(this).get(RegisterViewModel.class);

        mMainViewModel = new ViewModelProvider(this,
                new ViewModelProvider.AndroidViewModelFactory(getApplication()))
                .get(MainViewModel.class);

        mMainViewModel.setFingerAlgAPI(new com.fingerprint.algorithm.FingerAlgAPI());
        mMainViewModel.communicationType.setValue(MainViewModel.COMMUNICATION_USB);
        mMainViewModel.setFingerApi(FingerApiFactory.getInstance(getApplicationContext(), FingerApiFactory.USB));
        mMainViewModel.changeAlgorithm("ISO");
    }

    private void setupObservers() {
        mMainViewModel.lastEnrolledTemplate.observe(this, this::handleEnrollmentTemplate);

        mMainViewModel.log.observe(this, this::handleScannerLogs);

        mMainViewModel.bm.observe(this, bitmap -> {
            if (bitmap != null) {
                binding.ivFinger.setImageBitmap(bitmap);
                if (binding.ivFingerOverlay != null)
                    binding.ivFingerOverlay.setVisibility(View.GONE);
            }
        });

        registerViewModel.getTotalEmployees().observe(this, count -> {
            if (count != null) {
                String text = getString(R.string.str__22_employees_registered, count);
                binding.btnViewAll.setText(text);
            }
        });
    }

    private void handleEnrollmentTemplate(byte[] template) {
        if (template == null || state != FlowState.ENROLLING) return;

        String empId = safeText(binding.etEmpId);
        String fullName = safeText(binding.etFullName);

        if (TextUtils.isEmpty(empId) || TextUtils.isEmpty(fullName)) return;

        String todayDate = new SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(new Date());
        byte[] imageBytes = bitmapToBytes(mMainViewModel.bm.getValue());

        String phoneNumber = safeText(binding.etPhoneNumber);
        String department = safeText(binding.etDepartment);
        String role = getSelectedRole();

        registerViewModel.register(empId, fullName, template, imageBytes, todayDate,
                phoneNumber, department, role, () -> {

                    if (fingerDialog != null && fingerDialog.isShowing()) {
                        fingerDialog.dismiss();
                    }

                    showToast("User registered successfully");
                    resetUI();
                    mMainViewModel.lastEnrolledTemplate.setValue(null);
                    return null;
                });
    }

    private String getSelectedRole() {
        int selectedId = binding.roleRadioGroup.getCheckedRadioButtonId();

        if (selectedId == R.id.rbAdmin) {
            return "Admin";
        } else {
            return "Employee";
        }
    }

    private void handleScannerLogs(String logText) {
        if (logText == null) return;

        binding.tvStatus.setText(logText);
        android.util.Log.d("FingerprintFlow", "Currentt Log: " + logText);

        if (state == FlowState.ENROLLING) {
            if (logText.contains("first")) {
                binding.tvStatus.setText("1/3: Place finger firmly...");
            } else if (logText.contains("second")) {
                binding.tvStatus.setText("2/3: Place same finger again...");
            } else if (logText.contains("third")) {
                binding.tvStatus.setText("3/3: Last time, scanning...");
            } else if (logText.contains("Lift finger")) {
                binding.tvStatus.setText("Good! Now lift your finger.");
            }
        }

        if (state == FlowState.SEARCHING && logText.contains("[HOST SEARCH]")) {
            handleSearchLogic(logText);
        } else if (state == FlowState.ENROLLING && logText.contains("[HOST ENROLL]")) {
            handleEnrollLogic(logText);
        }
    }

    private void handleSearchLogic(String log) {
        if (log.contains("Success")) {
            if (fingerDialog != null) fingerDialog.dismiss();
            state = FlowState.IDLE;
            blockEnroll = true;
            showToast("This fingerprint is already registered");
        } else if (log.contains("Failed")) {
            if (blockEnroll) {
                state = FlowState.IDLE;
                return;
            }
            startEnrollmentProcess();
        }
    }

    private void startEnrollmentProcess() {
        String empId = safeText(binding.etEmpId);
        String fullName = safeText(binding.etFullName);

        if (TextUtils.isEmpty(empId) || TextUtils.isEmpty(fullName)) {
            state = FlowState.IDLE;
            showToast("Please enter all details");
            return;
        }

        state = FlowState.ENROLLING;
        binding.tvStatus.setText("Place finger to enroll");

        mMainViewModel.hostUserId.setValue(empId);
        mMainViewModel.hostEnroll();
    }

    private void handleEnrollLogic(String log) {
        if (log.contains("Fail") || log.contains("Failed")) {
            if (fingerDialog != null) fingerDialog.dismiss();
            state = FlowState.IDLE;
            showToast("Registration failed");
        }
    }

    private void onCaptureClicked() {
        ensureDeviceOpen(() -> {
            if (state != FlowState.IDLE) return;

            if (TextUtils.isEmpty(safeText(binding.etEmpId)) ||
                    TextUtils.isEmpty(safeText(binding.etFullName))) {
                showToast("Fill all fields");
                return;
            }

            showFingerDialog();

            blockEnroll = false;
            state = FlowState.SEARCHING;
            binding.tvStatus.setText("Checking fingerprint...");
            mMainViewModel.hostSearch();
        });
    }

    private void showFingerDialog() {
        fingerDialog = new Dialog(this);
        fingerDialog.setContentView(R.layout.dialog_fingerprint);
        fingerDialog.setCancelable(false);

        fingerDialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);

        TextView tvStatusDialog = fingerDialog.findViewById(R.id.tvStatusDialog);
        MaterialButton btnCancel = fingerDialog.findViewById(R.id.btnCancel);

        btnCancel.setOnClickListener(v -> {
            fingerDialog.dismiss();
            state = FlowState.IDLE;
        });

        fingerDialog.show();
    }

    private void resetUI() {
        binding.etEmpId.setText("");
        binding.etFullName.setText("");
        binding.etPhoneNumber.setText("");
        binding.etDepartment.setText("");

        if (binding.ivFingerOverlay != null)
            binding.ivFingerOverlay.setVisibility(View.VISIBLE);

        state = FlowState.IDLE;
        blockEnroll = false;
    }

    private void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    public static byte[] bitmapToBytes(Bitmap bitmap) {
        if (bitmap == null) return null;
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
        return stream.toByteArray();
    }

    private static String safeText(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void ensureDeviceOpen(Runnable onReady) {
        Boolean isOpen = mMainViewModel.opened.getValue();

        if (Boolean.TRUE.equals(isOpen)) {
            onReady.run();
        } else if (checkUsbDevicesAndOpenIfPossible()) {
            binding.tvStatus.setText("Opening device...");
            onReady.run();
        } else {
            showToast("Connect fingerprint device first.");
        }
    }

    private boolean checkUsbDevicesAndOpenIfPossible() {
        UsbManager usbManager = (UsbManager) getSystemService(Context.USB_SERVICE);
        HashMap<String, UsbDevice> map = usbManager.getDeviceList();

        for (UsbDevice device : map.values()) {
            if (isFingerprintDevice(device)) {
                requestPermissionAndOpen(usbManager, device);
                return true;
            }
        }
        return false;
    }

    private boolean isFingerprintDevice(UsbDevice d) {
        return (d.getVendorId() == FingerApiFactory.VC_VID && d.getProductId() == FingerApiFactory.VC_PID) ||
                (d.getVendorId() == FingerApiFactory.MSC_VID && d.getProductId() == FingerApiFactory.MSC_PID);
    }

    private void requestPermissionAndOpen(UsbManager usbManager, UsbDevice device) {
        if (!usbManager.hasPermission(device)) {
            PendingIntent pi = PendingIntent.getBroadcast(
                    this, 0,
                    new Intent(ACTION_USB_PERMISSION),
                    PendingIntent.FLAG_IMMUTABLE
            );
            usbManager.requestPermission(device, pi);
        } else {
            mMainViewModel.openDevice();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerUsbReceiver();
        checkUsbDevicesAndOpenIfPossible();
    }

    @Override
    protected void onStop() {
        super.onStop();
        unregisterUsbReceiver();

        if (Boolean.TRUE.equals(mMainViewModel.video.getValue())) {
            mMainViewModel.viewOff();
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private void registerUsbReceiver() {
        if (mUsbReceiver != null) return;

        mUsbReceiver = new USBReceiver();
        IntentFilter filter = new IntentFilter(ACTION_USB_PERMISSION);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
        filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(mUsbReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(mUsbReceiver, filter);
        }
    }

    private void unregisterUsbReceiver() {
        if (mUsbReceiver != null) {
            unregisterReceiver(mUsbReceiver);
            mUsbReceiver = null;
        }
    }

    private class USBReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();

            if (ACTION_USB_PERMISSION.equals(action)) {
                if (intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)) {
                    mMainViewModel.openDevice();
                } else {
                    showToast("USB permission denied");
                }
            } else if (UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)) {
                mMainViewModel.closeDevice();
                showToast("Device detached");
            }
        }
    }
}