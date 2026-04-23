package com.example.fingerprint.utils;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Log;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.example.fingerprint.R;
import com.fingerprint.bean.AESConfig;
import com.fingerprint.bean.CaptureConfig;
import com.fingerprint.bean.CaptureDetail;
import com.fingerprint.bean.CaptureRequest;
import com.fingerprint.bean.MXDeviceInfo;
import com.fingerprint.bean.MXDigitalid;
import com.fingerprint.bean.PidOptions;
import com.fingerprint.bean.RdsInfo;
import com.fingerprint.callback.FpPreviewCallBack;
import com.fingerprint.cipher.GetX509PubKey;
import com.fingerprint.cipher.RSAEncrypt;
import com.fingerprint.common.MxErrorCode;
import com.fingerprint.common.MxImage;
import com.fingerprint.common.MxResult;
import com.fingerprint.driver.FingerApi;
import com.fingerprint.driver.spi.FingerApiSpiWrapper;
import com.fingerprint.driver.uart.FingerApiUartWrapper;
import com.fingerprint.driver.usb.FingerApiUsbWrapper;
import com.neutral.fingerprint.ISOANSI;
import com.fingerprint.algorithm.FingerAlgAPI;
import com.fingerprint.utils.JBase64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainViewModel extends AndroidViewModel {
    private static final String TAG = "MainViewModel";
    /**
     * usb virtual serial port or usb msc
     */
    public static final int COMMUNICATION_USB = 0;
    /**
     * uart
     */
    public static final int COMMUNICATION_UART = 1;
    /**
     * spi
     */
    public static final int COMMUNICATION_SPI = 2;

    public MainViewModel(Application application) {
        super(application);
        Log.d(TAG, "MainViewModel init");
       // communicationTypeRadio.setValue(R.id.rb_usb);
    }

    //public MutableLiveData<Boolean> hasDevices = new MutableLiveData<>(false);
    private final Context mContext = getApplication();
    private FingerApi mFingerApi;
    private FingerAlgAPI mFingerAlgAPI;
    private final DiskTemplates mDiskTemplates = new DiskTemplates();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    //Communication type [0: usb virtual serial port] [1: serial port] [2: SPI]
    public MutableLiveData<Integer> communicationType = new MutableLiveData<>(COMMUNICATION_USB);
    public MutableLiveData<Integer> communicationTypeRadio = new MutableLiveData<>();

    public MutableLiveData<Boolean> opened = new MutableLiveData<>(false);
    public MutableLiveData<Boolean> busy = new MutableLiveData<>();
    public MutableLiveData<String> log = new MutableLiveData<>();
    public MutableLiveData<Bitmap> bm = new MutableLiveData<>();
    public MutableLiveData<Boolean> video = new MutableLiveData<>(false);
    public MutableLiveData<Integer> featureType = new MutableLiveData<>();
    private String hostFeatureNameNow = "";
    public MutableLiveData<Integer> hostFeatureType = new MutableLiveData<>(1);
    public MutableLiveData<Integer> bufferId = new MutableLiveData<>(-1);
    public MutableLiveData<String> hostUserId = new MutableLiveData<>();
    public MutableLiveData<Boolean> encrypted = new MutableLiveData<>(false);
    public MutableLiveData<Boolean> latent = new MutableLiveData<>(false);
    public MutableLiveData<Boolean> lfd = new MutableLiveData<>(false);
    public MutableLiveData<Integer> lfdLevel = new MutableLiveData<>(2);
    public MutableLiveData<Boolean> nfiq = new MutableLiveData<>(false);
    public MutableLiveData<Integer> nfiqLevel = new MutableLiveData<>(2);
    public MutableLiveData<String> comPath = new MutableLiveData<>("/dev/ttyHSL2");
    public MutableLiveData<Integer> baudRate = new MutableLiveData<>(4);
    public int[] baudRateValue = {9600, 19200, 38400, 57600, 115200, 230400, 460800, 921600};
    //new
    public MutableLiveData<Boolean> authResult = new MutableLiveData<>();
    public MutableLiveData<String> authMatchedUserId = new MutableLiveData<>();
    public MutableLiveData<String> enrollTemplateId = new MutableLiveData<>();

    public MutableLiveData<String> comPathSpi = new MutableLiveData<>("/dev/spidev1.0");
    public MutableLiveData<Integer> speed = new MutableLiveData<>(3);
    public int[] speedValue = {1024 * 1024, 2 * 1024 * 1024, 3 * 1024 * 1024, 4 * 1024 * 1024, 5 * 1024 * 1024,
            6 * 1024 * 1024, 7 * 1024 * 1024, 8 * 1024 * 1024, 9 * 1024 * 1024, 10 * 1024 * 1024};

    //public MutableLiveData<Boolean> firstInit = new MutableLiveData<>(true);
    private MxImage templateMxImage;
    //L1
    public MutableLiveData<Integer> fType = new MutableLiveData<>(0);
    public String[] fTypeValue = {"FIR", "0", "FMR", "1"};
    public MutableLiveData<Integer> fCount = new MutableLiveData<>();
    public MutableLiveData<Integer> fTimeout = new MutableLiveData<>();
    public MutableLiveData<Boolean> pidDataStatus = new MutableLiveData<>(false);
    ////L1 can't get image; so the upper and lower computer functions in L1 mode do not get image
    //public MutableLiveData<Boolean> isL1Mode = new MutableLiveData<>(false);
    //security
    public MutableLiveData<Integer> securityDataLen = new MutableLiveData<>(2048);
    private byte[] aesGcmNoPaddingEncryptionData;
    //cert
    public MutableLiveData<Integer> fileType = new MutableLiveData<>(0);
    public MutableLiveData<Integer> location = new MutableLiveData<>();

    public MutableLiveData<String> deviceVersion = new MutableLiveData<>();

    public MutableLiveData<byte[]> lastEnrolledTemplate = new MutableLiveData<>();

    /**
     * Minimum acceptable number of fingerprint minutiae points
     */
    private static final int MIN_MINUTIAE_COUNT = 12;

    public MutableLiveData<Boolean> supportsDeviceAlgorithm = new MutableLiveData<>(true);
    public MutableLiveData<Boolean> supportsLFDAlgorithm = new MutableLiveData<>(true);
    // L1 not
    public MutableLiveData<Boolean> isL1Device = new MutableLiveData<>(false);

    //Fingerprint devices model
    public MutableLiveData<String> moduleName = new MutableLiveData<>();

    //The fingerprint device supports a maximum number of fingerprint features
    public MutableLiveData<Integer> storeMaxNumber = new MutableLiveData<>(1000);

    public void setFingerApi(FingerApi fingerApi) {
        mFingerApi = fingerApi;
    }

    public void setFingerAlgAPI(FingerAlgAPI fingerAlgAPI) {
        mFingerAlgAPI = fingerAlgAPI;
    }

    public void openDevice() {
        log.setValue(null);
        busy.setValue(true);
        supportsDeviceAlgorithm.setValue(true);
        executor.execute(() -> {
            if (communicationType.getValue() != null && communicationType.getValue() == COMMUNICATION_UART) {
                //serial port
                ((FingerApiUartWrapper) mFingerApi).setComPath(comPath.getValue());
                int baudRateTemp = 4;
                if (baudRate.getValue() != null) baudRateTemp = baudRate.getValue();
                ((FingerApiUartWrapper) mFingerApi).setBaudRate(baudRateValue[baudRateTemp]);
                //or ((FingerApiUartWrapper) mFingerApi).setComPathBaudRate(comPath.getValue(), baudRateValue[baudRate.getValue()]);
            } else if (communicationType.getValue() != null && communicationType.getValue() == COMMUNICATION_SPI) {
                String comPathSpi = "/dev/spidev1.0";
                if (this.comPathSpi.getValue() != null) comPathSpi = this.comPathSpi.getValue();
                ((FingerApiSpiWrapper) mFingerApi).setCom(comPathSpi);
                int speed = 4 * 1024 * 1024;
                if (this.speed.getValue() != null) speed = speedValue[this.speed.getValue()];
                ((FingerApiSpiWrapper) mFingerApi).setSpeed(speed);
            }
            int i = mFingerApi.openDevice();
            if (i >= 0) {
                //get device module
                MxResult<String[]> deviceFactoryInfo = mFingerApi.getDeviceFactoryInfo();
                if (deviceFactoryInfo.isSuccess()) {
                    Log.d(TAG, "Module: " + deviceFactoryInfo.getData()[1]);
                    moduleName.postValue(deviceFactoryInfo.getData()[1]);
                }

                //get device Store Max Number
                MxResult<int[]> getStoreMaxNumber = mFingerApi.getStoreMaxNumber(0);
                if (getStoreMaxNumber.isSuccess()) {
                    storeMaxNumber.postValue(getStoreMaxNumber.getData()[1]);
                }

                //get device version for show MOSIP or L1
                MxResult<String> version = mFingerApi.getDeviceInfo();
                if (version.isSuccess()) {
                    deviceVersion.postValue(version.getData());
                }

                StringBuilder msg = new StringBuilder();
                opened.postValue(true);
                msg.append("[OPEN]\nSuccess");
                //auth alg
                MxResult<?> algHandshakeInit = mFingerApi.algHandshakeInit();
                if (!algHandshakeInit.isSuccess()) {
                    log.postValue("[INIT HANDS SHAKE]\nFailed\n" + algHandshakeInit.getCode());
                    busy.postValue(false);
                    return;
                }
                if (version.getData() != null && !version.getData().contains("SM-92M-V1.0.6") &&
                        !version.getData().contains("SM-92M-S-V1.0.6")) {
                    //V1.0.6 does not support algorithmic handshakes

                    //get module feature type
                    MxResult<Integer> result = mFingerApi.getFeatureType();
                    if (!result.isSuccess()) {
                        log.postValue("[GET FEATURE TYPE]\nFailed\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
                        busy.postValue(false);
                        return;
                    }
                    featureType.postValue(result.getData());
                    msg.append("\n[GET FEATURE TYPE]\nSuccess");

                    int initDevice = mFingerAlgAPI.initDevice(mContext);
                    if (initDevice != 0) {
                        log.postValue("[AUTH ALG]\nFailed\n" + initDevice);
                        busy.postValue(false);
                        return;
                    }
                    msg.append("\n[AUTH ALG]\nSuccess");
                } else {
                    Log.d(TAG, "is SM-92M-V1.0.6, so TEMPLATE(MODULE) are not supported");
                    supportsDeviceAlgorithm.postValue(false);
                }

                if (version.getData() != null && version.getData().contains("V3.")) {
                    Log.d(TAG, "This is SM-92-L1, so Capture, TEMPLATE(HOST) and TEMPLATE(MODULE) are not supported");
                    isL1Device.postValue(true);
                } else {
                    isL1Device.postValue(false);
                }

                if (version.getData() != null && !version.getData().contains("811") &&
                        !version.getData().contains("812") &&
                        !version.getData().contains("822") &&
                        !version.getData().contains("FPR-220K3-VCOM")) {
                    //auth lfd alg, If it is serial communication, the algorithm can not be authenticated
                    MxResult<?> authLFDResidualAlg = mFingerApi.authLFDResidualAlg(mContext);
                    if (!authLFDResidualAlg.isSuccess()) {
                        log.postValue("[AUTH LFD ALG]\nFailed\n" + authLFDResidualAlg);
                        busy.postValue(false);
                        return;
                    }
                    msg.append("\n[AUTH LFD ALG]\nSuccess");
                    supportsLFDAlgorithm.postValue(true);
                } else {
                    supportsLFDAlgorithm.postValue(false);
                }

                log.postValue(msg.toString());
            } else {
                if (communicationType.getValue() == COMMUNICATION_UART &&
                        i == MxErrorCode.FAILED_TO_READ_DATA.getCode())
                    log.postValue("[OPEN]\nFailed\n" + i + "\nPlease check your com and baud rate");
                else
                    log.postValue("[OPEN]\nFailed\n" + i);
            }
            busy.postValue(false);
        });
    }

    public void closeDevice() {
        log.setValue(null);
        bm.setValue(null);
        templateMxImage = null;
        moduleName.setValue(null);
        if (mFingerApi == null) {
            log.setValue("[CLOSE]\nHas been closed");
            return;
        }
        int i = mFingerApi.closeDevice();
        mFingerApi.algHandshakeFree();
        mFingerApi.freeLFDResidualAlg();
        mFingerAlgAPI.free();
        if (i >= 0) {
            opened.setValue(false);
            log.setValue("[CLOSE]\nSuccess");
        } else {
            log.setValue("[CLOSE]\nFailed\n" + i);
        }
    }

    public void setBaudRate() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.setDeviceBaudRate(baudRate.getValue() + 1);
            if (!result.isSuccess()) {
                log.postValue("[SET BAUD RATE]\nFailed\n\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
                busy.postValue(false);
                return;
            }
            int closeResult = mFingerApi.closeDevice();
            if (closeResult != 0) {
                log.postValue("[SET BAUD RATE]\nFailed\nCLOSE FAIL Code: " + closeResult);
                busy.postValue(false);
                return;
            }
            SystemClock.sleep(100);
            ((FingerApiUartWrapper) mFingerApi).setComPath(comPath.getValue());
            ((FingerApiUartWrapper) mFingerApi).setBaudRate(baudRateValue[baudRate.getValue()]);
            int openResult = mFingerApi.openDevice();
            if (openResult != 0) {
                log.postValue("[SET BAUD RATE]\nFailed\nOPEN FAIL Code: " + openResult);
                busy.postValue(false);
                return;
            }
            log.postValue("[SET BAUD RATE]\nSuccess");
            busy.postValue(false);
        });
    }

    public void getAlgorithmVersion() {
        log.setValue("[ALGORITHM VERSION]\nSuccess\n" + mFingerAlgAPI.getFpAlgVersion());
    }

    public void getSDKVersion() {
        executor.execute(() -> {
            String result = mFingerApi.getSDKVersion();
            log.postValue("[SDK DRIVER VERSION]\nSuccess\n" + result);
        });
    }

    public void getFRAlgVersion() {
        executor.execute(() -> {
            String result = mFingerApi.getRFDAlgVersion();
            if (result != null) {
                log.postValue("[FINGER RESIDUAL ALG VERSION]\nSuccess\n" + result);
                Log.d(TAG, "[FINGER RESIDUAL ALG VERSION]\nSuccess\n" + result);
            } else log.postValue("[FINGER RESIDUAL ALG VERSION]\nFailed");
        });
    }

    public void getLiveAlgVersion() {
        executor.execute(() -> {
            String result = mFingerApi.getLFDAlgVersion();
            if (result != null) {
                log.postValue("[FINGER LIVE ALG VERSION]\nSuccess\n" + result);
                Log.d(TAG, "[FINGER LIVE ALG VERSION]\nSuccess\n" + result);
            } else log.postValue("[FINGER LIVE ALG VERSION]\nFailed");
        });
    }

    public void getDeviceInfo() {
        log.setValue(null);
        executor.execute(() -> {
            MxResult<String> result = mFingerApi.getDeviceInternalVersion();
            if (result.isSuccess()) {
                log.postValue("[DEVICE VERSION]\nSuccess\n" + result.getData());
            } else {
                log.postValue("[DEVICE VERSION]\nFailed\n\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
            }
        });
    }

    public void getCapacity() {
        log.setValue(null);
        executor.execute(() -> {
            MxResult<String> result = mFingerApi.getStoreMaxNumber();
            if (result.isSuccess()) {
                log.postValue("[CAPACITY]\nSuccess\n" + result.getData());
            } else {
                log.postValue("[CAPACITY]\nFailed\n\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
            }
        });
    }

    public void getDeviceSerialNumber() {
        log.setValue(null);
        executor.execute(() -> {
            MxResult<String> result = mFingerApi.getDeviceSerialNumber();
            if (result.isSuccess()) {
                log.postValue("[DEVICE SERIAL NUMBER]\nSuccess\n" + result.getData());
            } else {
                log.postValue("[DEVICE SERIAL NUMBER]\nFailed\n\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
            }
        });
    }

    public void getFinalImage() {
        log.setValue(null);
        executor.execute(() -> {
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long startTime = System.currentTimeMillis();
            MxResult<MxImage> result = getImage();
            long uploadImageTime = System.currentTimeMillis();
            long endTime = 0;
            long captureTime;
            if (result.getData() != null && result.getData().time != 0L)
                captureTime = result.getData().time;
            else captureTime = uploadImageTime - startTime;
            if (communicationType.getValue() != null && communicationType.getValue() == COMMUNICATION_UART &&
                    result.isSuccess()) {
                //serial port need upload image
                log.postValue("[CAPTURE]\nSuccess\nCaptureTime: " + captureTime + "ms\nUploading fingerprint image");
                result = mFingerApi.uploadImage();
                endTime = System.currentTimeMillis();
                if (result.isSuccess()) {
                    showFingerImage(result.getData());
                }
            }
            busy.postValue(false);
            if (result.isSuccess()) {
                if (endTime == 0) {
                    log.postValue("[CAPTURE]\nSuccess\nTime: " + captureTime + "ms");
                } else
                    log.postValue("[CAPTURE]\nSuccess\nCaptureTime: " + captureTime + "ms\nUploadTime: " + (endTime - uploadImageTime) + "ms");
            } else {
                log.postValue(transform("[CAPTURE]\nFailed", result));
            }
        });
    }
    public void getOSVersion() {
        String osVersion = "Android " + android.os.Build.VERSION.RELEASE;
        log.postValue("[OS VERSION]\nSuccess\n" + osVersion);
    }
    private String transform(String tag, MxResult<?> result) {
        StringBuilder msg = new StringBuilder();
        msg.append(tag).append("\n");
        if (result.getCode() == MxErrorCode.ACQUISITION_TIMEOUT.getCode()) {
            msg.append("Timeout");
        } else if (result.getCode() == MxErrorCode.LATENT_INITIALIZATION_EXCEPTION.getCode()) {
            msg.append("Latent library init failed");
        } else if (result.getCode() == MxErrorCode.LATENT_EXCEPTION.getCode()) {
            msg.append("Latent reject");
        } else if (result.getCode() == MxErrorCode.NFIQ_EXCEPTION.getCode()) {
            msg.append("NFIQ reject");
            msg.append("\nPlease clean the scanner surface and place your finger in the center of the scanner surface.");
        } else if (result.getCode() == MxErrorCode.LFD_EXCEPTION.getCode()) {
            msg.append("LFD reject");
        } else if (result.getCode() == MxErrorCode.AREA_EXCEPTION.getCode()) {
            msg.append("Area reject");
            msg.append("\nPlace your finger in the center of the scanner surface.");
        } else if (result.getCode() == MxErrorCode.INSTRUCTION_EXECUTION_EXCEPTION.getCode()) {
            if (result.getSw1() == 1) {
                msg.append("operation failed");
            } else if (result.getSw1() == 41) {
                msg.append("Instruction timeout");
            } else if (result.getSw1() == 43) {
                msg.append("Mismatch");
            } else if (result.getSw1() == 44) {
                msg.append("Failed to generate template");
            } else if (result.getSw1() == 70) {
                msg.append("Failed to synthesize template");
            } else if (result.getSw1() == 71) {
                msg.append("Search failed");
            } else if (result.getSw1() == 72) {
                msg.append("Incorrect Buffer ID value");
            } else if (result.getSw1() == 73) {
                msg.append("invalid Buffer ID");
            } else if (result.getSw1() == 74) {
                msg.append("A template already exists at the Buffer ID");
            } else if (result.getSw1() == 75) {
                msg.append("No template exists at the Buffer ID");
            } else if (result.getSw1() == 76) {
                msg.append("The fingerprint is already enrolled");
            } else if (result.getSw1() == 77) {
                msg.append("No free Buffer ID");
            } else {
                msg.append(result.getSw1());
            }
        } else {
            msg.append(result.getCode());
            msg.append("\n");
            msg.append(result.getMsg());
            msg.append("\n");
            msg.append(result.getSw1());
        }
        return msg.toString();
    }

    private MxResult<MxImage> getImage() {
        int communicationType = COMMUNICATION_USB;
        if (this.communicationType.getValue() != null)
            communicationType = this.communicationType.getValue();
        if (communicationType == COMMUNICATION_UART) {
            //serial port
            CaptureConfig.Builder captureConfigBuilder = new CaptureConfig.Builder()
                    .setTimeout(CaptureConfig.DEFAULT_TIMEOUT)
                    .setAreaScore(25);
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                captureConfigBuilder
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE);
            }
            CaptureConfig captureConfig = captureConfigBuilder.build();

            return mFingerApi.getImage(captureConfig);
        } else {
            //usb virtual serial port or usb
            CaptureConfig.Builder captureConfigBuilder = new CaptureConfig.Builder()
                    .setNfiqLevel(Boolean.TRUE.equals(nfiq.getValue()) ? (nfiqLevel.getValue() + 1) : 0)
                    //.setLatentLevel(Boolean.TRUE.equals(latent.getValue()) ? 3 : 0)
                    .setLfdLevel(Boolean.TRUE.equals(lfd.getValue()) ? (lfdLevel.getValue() + 1) : 0)
                    .setTimeout(CaptureConfig.DEFAULT_TIMEOUT)
                    .setAreaScore(45);
            //.setPreviewCallBack(previewCallBack);
            if (deviceVersion.getValue() != null && deviceVersion.getValue().contains("93")) {
                captureConfigBuilder.setAreaScore(25);
            }

            if (Boolean.TRUE.equals(encrypted.getValue())) {
                captureConfigBuilder
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE);
            }
            CaptureConfig captureConfig = captureConfigBuilder.build();

            MxResult<MxImage> result = mFingerApi.getImage(captureConfig);
            if (result.isSuccess() && result.getData() != null && result.getData().data != null)
                showFingerImage(result.getData());
            return result;
        }
    }

    public void viewOn() {
        if (video.getValue() == null || !video.getValue()) {
            video.setValue(true);
            executor.execute(() -> {
                busy.postValue(true);
                log.postValue(null);
                bm.postValue(null);
                templateMxImage = null;
                mFingerApi.lamp(0, 1);
                while (video.getValue()) {
                    long st = System.currentTimeMillis();

                    CaptureConfig.Builder captureConfigBuilder = new CaptureConfig.Builder()
                            .setNfiqLevel(Boolean.TRUE.equals(nfiq.getValue()) ? (nfiqLevel.getValue() + 1) : 0)
                            //.setLatentLevel(Boolean.TRUE.equals(latent.getValue()) ? 3 : 0)
                            .setLfdLevel(Boolean.TRUE.equals(lfd.getValue()) ? (lfdLevel.getValue() + 1) : 0)
                            .setTimeout(CaptureConfig.DEFAULT_TIMEOUT)
                            .setAreaScore(45)
                            .setPreviewCallBack(previewCallBack);
                    if (deviceVersion.getValue() != null && deviceVersion.getValue().contains("93")) {
                        captureConfigBuilder.setAreaScore(25);
                    }
                    CaptureConfig captureConfig = captureConfigBuilder.build();
                    MxResult<MxImage> result = mFingerApi.getVideoImage(captureConfig);

                    if (result.getData() != null && result.getData().data != null) {
                        showFingerImage(result.getData());
                    }
                    if (result.isSuccess()) {
                        long imageQualityTime = System.currentTimeMillis();
                        int imageQuality = mFingerAlgAPI.getImageQuality(result.getData().data, result.getData().width, result.getData().height);
                        long imageQualityTimeEnd = System.currentTimeMillis();
                        log.postValue("[VIDEO]\nSuccess\nImage Score: " + imageQuality + "\nArea : " +
                                result.getData().tag + "\n" + result.getMsg() + "\nQuality Time : " +
                                (imageQualityTimeEnd - imageQualityTime) + "ms\nAll Time : " +
                                (imageQualityTimeEnd - st) + "ms");
                    } else {
                        //video.postValue(false);
                        log.postValue(transform("[VIDEO]\nFailed", result));
                    }

                }
                mFingerApi.lamp(0, 0);
                busy.postValue(false);
            });
        }
    }

    public void viewOff() {
        if (video.getValue() != null && video.getValue()) {
            video.postValue(false);
        }
    }

    private final FpPreviewCallBack previewCallBack = (Sm92MSApi, captureConfig, mxImage) -> {
        showFingerImage(mxImage);
    };

    private void showFingerImage(MxImage mxImage) {
        if (mxImage == null) {
            bm.postValue(null);
            templateMxImage = null;
        } else {
            templateMxImage = mxImage;
            byte[] imageDate = new byte[mxImage.width * mxImage.height + 1078];
            mFingerAlgAPI.convertRawToBMP(mxImage.data, mxImage.width, mxImage.height, imageDate);
            Bitmap bitmap = BitmapFactory.decodeByteArray(imageDate, 0, imageDate.length);
            bm.postValue(bitmap);
        }
    }

    public void detectFinger() {
        log.setValue(null);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.detectFinger();
            if (result.isSuccess()) {
                if (result.getData()) {
                    log.postValue("[DETECT FINGER]\nSuccess\nhas finger");
                } else {
                    log.postValue("[DETECT FINGER]\nSuccess\nno finger");
                }
            } else if (!result.isSuccess() && result.getSw1() == 1) {
                log.postValue("[DETECT FINGER]\nSuccess\nno finger");
            } else {
                log.postValue(transform("[DETECT FINGER]\nFailed", result));
            }
        });
    }

    public void setFeatureType(int type) {
        Log.d(TAG, "setFeatureType : " + type);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.setFeatureType(type);
            if (result.isSuccess()) {
                log.postValue("[SET FEATURE TYPE]\nSuccess");
                featureType.postValue(type);
            } else {
                log.postValue("[SET FEATURE TYPE]\nFailed\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
            }
        });
    }

    public void enroll() {
        if (bufferId.getValue() == null || bufferId.getValue() < 0) {
            log.setValue("[ENROLL]\nFail\nPlease input buffer id");
            busy.setValue(false);
            return;
        }
        busy.setValue(true);
        bm.setValue(null);
        templateMxImage = null;
        log.setValue("[ENROLL]\nPlease wait...");
        executor.execute(() -> {
            long startTime = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageTime = System.currentTimeMillis();
            if (getImage.isSuccess()) {
                MxResult<Boolean> result;
                if (Boolean.TRUE.equals(encrypted.getValue())) {
                    CaptureConfig uploadConfig = new CaptureConfig.Builder()
                            .setAESConfig(new AESConfig.Builder().setKey("1234567890123456")
                                    .setMode("ECB").setPadding("PKCS5Padding").build())
                            .setAESStatus(CaptureConfig.AES_DEVICE)
                            .build();
                    result = mFingerApi.enroll(1, bufferId.getValue(), false, uploadConfig);
                } else {
                    result = mFingerApi.enroll(1, bufferId.getValue(), false);
                }
                if (result.isSuccess()) {
                    long captureTime;
                    if (getImage.getData() != null && getImage.getData().time != 0L)
                        captureTime = getImage.getData().time;
                    else captureTime = getImageTime - startTime;
                    log.postValue("[ENROLL]\nSuccess\nCapture Time: " + captureTime +
                            "\nEnroll Time: " + (System.currentTimeMillis() - getImageTime) + "ms");
                } else {
                    log.postValue(transform("[ENROLL]\nFail", result));
                }
            } else {
                log.postValue(transform("[ENROLL]\nFail", getImage));
            }
            busy.postValue(false);
        });
    }

    public void verify() {
        if (bufferId.getValue() == null || bufferId.getValue() < 0) {
            log.setValue("[VERIFY]\nFail\nPlease input buffer id");
            busy.setValue(false);
            return;
        }
        busy.setValue(true);
        bm.setValue(null);
        templateMxImage = null;
        log.setValue("[VERIFY]\nPlease wait...");
        executor.execute(() -> {
            long startTime = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageTime = System.currentTimeMillis();
            if (getImage.isSuccess()) {
                MxResult<Boolean> result = mFingerApi.verify(1, bufferId.getValue());
                if (result.isSuccess()) {
                    long captureTime;
                    if (getImage.getData() != null && getImage.getData().time != 0L)
                        captureTime = getImage.getData().time;
                    else captureTime = getImageTime - startTime;
                    log.postValue("[VERIFY]\nSuccess\nCapture Time: " + captureTime +
                            "\nVerify Time: " + (System.currentTimeMillis() - getImageTime) + "ms");
                } else {
                    log.postValue(transform("[VERIFY]\nFail", result));
                }
            } else {
                log.postValue(transform("[VERIFY]\nFail", getImage));
            }
            busy.postValue(false);
        });
    }

    public void search() {
        busy.setValue(true);
        bm.setValue(null);
        templateMxImage = null;
        log.setValue("[SEARCH]\nPlease wait...");
        executor.execute(() -> {
            long startTime = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageTime = System.currentTimeMillis();
            if (getImage.isSuccess()) {
                int maxNumber = 1000;
                if (storeMaxNumber.getValue() != null) maxNumber = storeMaxNumber.getValue();
                MxResult<Integer> result = mFingerApi.search(0, maxNumber);
                if (result.isSuccess()) {
                    long captureTime;
                    if (getImage.getData() != null && getImage.getData().time != 0L)
                        captureTime = getImage.getData().time;
                    else captureTime = getImageTime - startTime;
                    log.postValue("[SEARCH]\nSuccess\nBufferId: " + result.getData() +
                            "\nCapture Time: " + captureTime +
                            "ms\nSearch Time: " + (System.currentTimeMillis() - getImageTime) + "ms");
                } else {
                    log.postValue(transform("[SEARCH]\nFail", result));
                }
            } else {
                log.postValue(transform("[SEARCH]\nFail", getImage));
            }
            busy.postValue(false);
        });
    }

    //new delete user method
    public void hostRemoveById(String empId, String typeName) {
        executor.execute(() -> {
            // ensure correct folder loaded
            changeAlgorithm(typeName); // "ISO"
            hostUserId.postValue(empId);
            boolean ok = mDiskTemplates.delete(empId);
            // reload so matcher updates immediately
            reloadHostDb(typeName);
            log.postValue(ok
                    ? "[HOST REMOVE]\nSuccess\nRemoved: " + empId
                    : "[HOST REMOVE]\nFailed\nNot found: " + empId);
        });
    }

    public void deleteFingerprintTemplate(String empId, String algoName) {
        executor.execute(() -> {
            // Ensure correct db loaded
            changeAlgorithm(algoName); // "ISO"

            boolean ok = mDiskTemplates.delete(empId);

            // IMPORTANT: reload in-memory matcher immediately
            File file = new File(mContext.getExternalFilesDir(null), algoName);
            if (!file.exists()) file.mkdirs();
            mDiskTemplates.refreshTemplatesFromFile(file.getAbsolutePath());

            log.postValue(ok
                    ? "[HOST REMOVE]\nSuccess\nRemoved: " + empId
                    : "[HOST REMOVE]\nFailed\nNot found: " + empId);
        });
    }

    public void delete() {
        if (bufferId.getValue() == null || bufferId.getValue() < 0) {
            log.postValue("[REMOVE]\nFail\nPlease input buffer id");
            busy.postValue(false);
            return;
        }
        executor.execute(() -> {
            if (bufferId.getValue() == null) return;
            Log.d(TAG, "delete " + bufferId.getValue());
            MxResult<Boolean> result = mFingerApi.fingerDelete(1, bufferId.getValue());

            if (result.isSuccess()) {
                log.postValue("[REMOVE]\nSuccess");
            } else {
                log.postValue(transform("[REMOVE]\nFail", result));
            }
        });
    }

    public void erase() {
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.fingerErase();

            if (result.isSuccess()) {
                log.postValue("[CLEAR]\nSuccess");
            } else {
                log.postValue("[CLEAR]\nFail\n" + result.getCode() + "\n" + result.getMsg() + "\n" + result.getSw1());
            }
        });
    }

    public void upload() {
        if (featureType.getValue() == null) {
            log.postValue("[UPLOAD]\nFail\nFeature Type is null");
            busy.postValue(false);
            return;
        }
        if (bufferId.getValue() == null || bufferId.getValue() < 0) {
            log.postValue("[UPLOAD]\nFail\nPlease input buffer id");
            busy.postValue(false);
            return;
        }
        executor.execute(() -> {
            MxResult<byte[]> result;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                result = mFingerApi.uploadFeature(1, bufferId.getValue(), featureType.getValue(), uploadConfig);
            } else {
                result = mFingerApi.uploadFeature(1, bufferId.getValue(), featureType.getValue());
            }
            if (result.isSuccess()) {
                File file = new File(mContext.getExternalFilesDir(null), "MODULE");
                if (!file.exists()) file.mkdirs();
                boolean save = FileUtils.writeFeatureToFile(result.getData(), file.getAbsolutePath(), "Type " + featureType.getValue() + " BufferId " + bufferId.getValue() + " feature.txt");
                log.postValue("[UPLOAD]\nSuccess\nSave Result: " + save);
            } else {
                log.postValue(transform("[UPLOAD]\nFail", result));
            }
        });
    }

    public void hostEnroll() {
        if (hostUserId.getValue() == null) {
            log.postValue("[HOST ENROLL]\nFail\nPlease input your id");
            return;
        }
        String userIdValue = hostUserId.getValue().trim();
        if (TextUtils.isEmpty(userIdValue)) {
            log.postValue("[HOST ENROLL]\nFail\nPlease input your id");
            busy.postValue(false);
            return;
        }
        final String userId = userIdValue.trim();
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);

            log.postValue("[HOST ENROLL]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST ENROLL]\nFail", getImage));
                busy.postValue(false);
                return;
            }
            if (getImage.getData() == null || getImage.getData().data == null) {
                log.postValue("[HOST ENROLL]\nFail\nImage is null");
                busy.postValue(false);
                return;
            }
            byte[] tempFeature = new byte[DiskTemplates.TEMPLATE_LENGTH];
            int[] templateLength = new int[1];
            int result = createTemplate(getImage.getData().data, getImage.getData().width, getImage.getData().height, tempFeature, templateLength);
            if (result < 0) {
                log.postValue("[HOST ENROLL]\nFail\nGet new template failed!\nCode : " + result);
                busy.postValue(false);
                return;
            }
            int index = searchTemplates(tempFeature, mDiskTemplates.count(), mDiskTemplates.getAll());
            long timeEnd = System.currentTimeMillis();
            if (index >= 0) {
                String userIdTemp = mDiskTemplates.getId(index);
                log.postValue("[HOST ENROLL]\nFail\nThe fingerprint has been enrolled , Id is : " + userIdTemp);

            /*    log.postValue(
                        "[HOST SEARCH]\nSuccess\nUser Id : " + id +
                                "\nCapture Time : " + start + "ms" +
                                "\nSearch Time : " + (timeEnd - getImageEndTime) + "ms"
                );*/
                busy.postValue(false);
                return;
            }
            boolean addToDbSuccess = mDiskTemplates.put(userId, Arrays.copyOf(tempFeature, templateLength[0]));
            lastEnrolledTemplate.postValue(
                    Arrays.copyOf(tempFeature, templateLength[0])
            );
            if (!addToDbSuccess) {
                log.postValue("[HOST ENROLL]\nFail\nThe id has been enrolled , Please re-enter id");
            } else {
                long captureTime;
                if (getImage.getData() != null && getImage.getData().time != 0L)
                    captureTime = getImage.getData().time;
                else captureTime = getImageEndTime - start;
                log.postValue("[HOST ENROLL]\nSuccess\nid : " + userId + "\nCapture Time : " + captureTime + "ms\nEnroll Time : " + (timeEnd - getImageEndTime) + "ms");
            }
            busy.postValue(false);
        });
    }

    /**
     * Host computer enroll under serial communication;
     * The reason is: The serial communication transmission is too slow, so no image are transmitted
     */
    public void hostEnrollForSerialPort() {
        if (featureType.getValue() == null) {
            log.postValue("[HOST ENROLL]\nFail\nFeature Type is null");
            busy.postValue(false);
            return;
        }
        if (hostUserId.getValue() == null) {
            log.postValue("[HOST ENROLL]\nFail\nPlease input your id");
            busy.postValue(false);
            return;
        }
        String userIdValue = hostUserId.getValue().trim();
        if (TextUtils.isEmpty(userIdValue)) {
            log.postValue("[HOST ENROLL]\nFail\nPlease input your id");
            busy.postValue(false);
            return;
        }
        final String userId = userIdValue.trim();
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);

            log.postValue("[HOST ENROLL]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST ENROLL]\nFail", getImage));
                busy.postValue(false);
                return;
            }

            MxResult<Boolean> enrollResult;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                enrollResult = mFingerApi.enroll(0, 0, false, uploadConfig);
            } else {
                enrollResult = mFingerApi.enroll(0, 0, false);
            }
            if (!enrollResult.isSuccess()) {
                log.postValue("[HOST ENROLL]\nFail\nGet new template failed!\nCode : " + enrollResult.getCode());
                busy.postValue(false);
                return;
            }
            MxResult<byte[]> result;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue(), uploadConfig);
            } else {
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue());
            }
            if (!result.isSuccess()) {
                log.postValue("[HOST ENROLL]\nFail\nupload template failed!\nCode : " + result.getCode());
                busy.postValue(false);
                return;
            }

            byte[] tempFeature = result.getData();
            int[] templateLength = new int[1];
            templateLength[0] = tempFeature.length;

            int index = searchTemplates(tempFeature, mDiskTemplates.count(), mDiskTemplates.getAll());
            long timeEnd = System.currentTimeMillis();
            if (index >= 0) {
                String userIdTemp = mDiskTemplates.getId(index);
                log.postValue("[HOST ENROLL]\nFail\nThe fingerprint has been enrolled , Id is : " + userIdTemp);
                busy.postValue(false);
                return;
            }
            boolean addToDbSuccess = mDiskTemplates.put(userId, Arrays.copyOf(tempFeature, templateLength[0]));
            if (!addToDbSuccess) {
                log.postValue("[HOST ENROLL]\nFail\nThe id has been enrolled , Please re-enter id");
            } else {
                long captureTime;
                if (getImage.getData() != null && getImage.getData().time != 0L)
                    captureTime = getImage.getData().time;
                else captureTime = getImageEndTime - start;
                log.postValue("[HOST ENROLL]\nSuccess\nid : " + userId + "\nCapture Time : " + captureTime + "ms\nEnroll Time : " + (timeEnd - getImageEndTime) + "ms");
            }
            busy.postValue(false);
        });
    }

    public void hostVerify() {
        if (hostUserId.getValue() == null) {
            log.postValue("[HOST VERIFY]\nFail\nPlease input your id");
            return;
        }
        String userIdValue = hostUserId.getValue().trim();
        if (TextUtils.isEmpty(userIdValue)) {
            log.postValue("[HOST VERIFY]\nFail\nPlease input your id");
            return;
        }
        final String userId = userIdValue.trim();
        byte[] selectTemplate = mDiskTemplates.get(userId);
        if (selectTemplate == null) {
            log.postValue("[HOST VERIFY]\nFail\nReason : Not found id : " + userId);
            return;
        }
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);
            log.postValue("[HOST VERIFY]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST VERIFY]\nFail", getImage));
                busy.postValue(false);
                return;
            }
            if (getImage.getData() == null || getImage.getData().data == null) {
                log.postValue("[HOST VERIFY]\nFail\nImage is null");
                busy.postValue(false);
                return;
            }
            byte[] tempFeature = new byte[DiskTemplates.TEMPLATE_LENGTH];
            Log.d(TAG, "hostVerify createTemplate start");
            int result = createTemplate(getImage.getData().data, getImage.getData().width, getImage.getData().height, tempFeature, null);
            Log.d(TAG, "hostVerify createTemplate end");
            if (result < 0) {
                log.postValue("[HOST VERIFY]\nFail\nGet new template failed!\nCode : " + result);
                busy.postValue(false);
                return;
            }
            Log.d(TAG, "hostVerify compareTemplates start");
            int score = compareTemplates(selectTemplate, tempFeature);
            Log.d(TAG, "hostVerify compareTemplates end");
            long timeEnd = System.currentTimeMillis();

            long captureTime;
            if (getImage.getData() != null && getImage.getData().time != 0L)
                captureTime = getImage.getData().time;
            else captureTime = getImageEndTime - start;

            if (score >= 34) {
                log.postValue("[HOST VERIFY]\nSuccess\nSimilar score : " + score + "\nCapture Time : " + captureTime + "ms\nVerify Time : " + (timeEnd - getImageEndTime) + "ms");
            } else if (score >= 0) {
                log.postValue("[HOST VERIFY]\nFailed\nSimilar score : " + score + "\nCapture Time : " + captureTime + "ms\nVerify Time : " + (timeEnd - getImageEndTime) + "ms");
            } else {
                log.postValue("[HOST VERIFY]\nError\nCode : " + score + "\nTime : " + (timeEnd - start) + "ms");
            }
            busy.postValue(false);
        });
    }

    /**
     * Host computer verify under serial communication;
     * The reason is: The serial communication transmission is too slow, so no image are transmitted
     */
    public void hostVerifyForSerialPort() {
        if (featureType.getValue() == null) {
            log.postValue("[HOST VERIFY]\nFail\nFeature Type is null");
            busy.postValue(false);
            return;
        }
        if (hostUserId.getValue() == null) {
            log.postValue("[HOST VERIFY]\nFail\nPlease input your id");
            return;
        }
        String userIdValue = hostUserId.getValue().trim();
        if (TextUtils.isEmpty(userIdValue)) {
            log.postValue("[HOST VERIFY]\nFail\nPlease input your id");
            return;
        }
        final String userId = userIdValue.trim();
        byte[] selectTemplate = mDiskTemplates.get(userId);
        if (selectTemplate == null) {
            log.postValue("[HOST VERIFY]\nFail\nReason : Not found id : " + userId);
            return;
        }
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);
            log.postValue("[HOST VERIFY]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST VERIFY]\nFail", getImage));
                busy.postValue(false);
                return;
            }

            MxResult<Boolean> enrollResult;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                enrollResult = mFingerApi.enroll(0, 0, false, uploadConfig);
            } else {
                enrollResult = mFingerApi.enroll(0, 0, false);
            }
            if (!enrollResult.isSuccess()) {
                log.postValue("[HOST VERIFY]\nFail\nGet new template failed!\nCode : " + enrollResult.getCode());
                busy.postValue(false);
                return;
            }
            MxResult<byte[]> result;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue(), uploadConfig);
            } else {
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue());
            }
            if (!result.isSuccess()) {
                log.postValue("[HOST VERIFY]\nFail\nupload template failed!\nCode : " + result.getCode());
                busy.postValue(false);
                return;
            }

            byte[] tempFeature = result.getData();


            Log.d(TAG, "hostVerify compareTemplates start");
            int score = compareTemplates(selectTemplate, tempFeature);
            Log.d(TAG, "hostVerify compareTemplates end");
            long timeEnd = System.currentTimeMillis();

            long captureTime;
            if (getImage.getData() != null && getImage.getData().time != 0L)
                captureTime = getImage.getData().time;
            else captureTime = getImageEndTime - start;

            if (score >= 25) {
                log.postValue("[HOST VERIFY]\nSuccess\nSimilar score : " + score + "\nCapture Time : " + captureTime + "ms\nVerify Time : " + (timeEnd - getImageEndTime) + "ms");
            } else if (score >= 0) {
                log.postValue("[HOST VERIFY]\nFailed\nSimilar score : " + score + "\nCapture Time : " + captureTime + "ms\nVerify Time : " + (timeEnd - getImageEndTime) + "ms");
            } else {
                log.postValue("[HOST VERIFY]\nError\nCode : " + score + "\nTime : " + (timeEnd - start) + "ms");
            }
            busy.postValue(false);
        });
    }

    public void hostSearch() {
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);
            log.postValue("[HOST SEARCH]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST SEARCH]\nFail", getImage));
                busy.postValue(false);
                return;
            }
            if (getImage.getData() == null || getImage.getData().data == null) {
                log.postValue("[HOST SEARCH]\nFail\nImage is null");
                busy.postValue(false);
                return;
            }
            byte[] tempFeature = new byte[DiskTemplates.TEMPLATE_LENGTH];
            int result = createTemplate(getImage.getData().data, getImage.getData().width, getImage.getData().height, tempFeature, null);
            if (result < 0) {
                log.postValue("[HOST SEARCH]\nFail\nGet new template failed!\nCode : " + result);
                busy.postValue(false);
                return;
            }
            int index = searchTemplates(tempFeature, mDiskTemplates.count(), mDiskTemplates.getAll());
            long timeEnd = System.currentTimeMillis();
            long captureTime = 0L;
            if (getImage.getData() != null && getImage.getData().time != 0L)
                captureTime = getImage.getData().time;
            else captureTime = getImageEndTime - start;
            if (index >= 0) {
                String id = mDiskTemplates.getId(index);
                authMatchedUserId.postValue(id);
                log.postValue("[HOST SEARCH]\nSuccess\nUser Id : " + id + "\nCapture Time : " + captureTime + "ms\nSearch Time : " + (timeEnd - getImageEndTime) + "ms");
            } else {
                //new
                authMatchedUserId.postValue(null); // ❗ very important
                log.postValue("[HOST SEARCH]\nFailed\nThe finger is not enrolled\nCapture Time : " + captureTime + "ms\nSearch Time : " + (timeEnd - getImageEndTime) + "ms");
            }
            busy.postValue(false);
        });
    }

    /**
     * Host computer search under serial communication;
     * The reason is: The serial communication transmission is too slow, so no image are transmitted
     */
    public void hostSearchForSerialPort() {
        if (featureType.getValue() == null) {
            log.postValue("[HOST SEARCH]\nFail\nFeature Type is null");
            busy.postValue(false);
            return;
        }
        executor.execute(() -> {
            if (bufferId.getValue() == null) bufferId.postValue(0);
            log.postValue("[HOST SEARCH]\nPlease wait...");
            busy.postValue(true);
            bm.postValue(null);
            templateMxImage = null;
            long start = System.currentTimeMillis();
            MxResult<MxImage> getImage = getImage();
            long getImageEndTime = System.currentTimeMillis();
            if (!getImage.isSuccess()) {
                log.postValue(transform("[HOST SEARCH]\nFail", getImage));
                busy.postValue(false);
                return;
            }


            MxResult<Boolean> enrollResult;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                enrollResult = mFingerApi.enroll(0, 0, false, uploadConfig);
            } else {
                enrollResult = mFingerApi.enroll(0, 0, false);
            }
            if (!enrollResult.isSuccess()) {
                log.postValue("[HOST SEARCH]\nFail\nGet new template failed!\nCode : " + enrollResult.getCode());
                busy.postValue(false);
                return;
            }
            MxResult<byte[]> result;
            if (Boolean.TRUE.equals(encrypted.getValue())) {
                CaptureConfig uploadConfig = new CaptureConfig.Builder()
                        .setAESConfig(new AESConfig.Builder().setKey("1234567890123456").setMode("ECB").setPadding("PKCS5Padding").build())
                        .setAESStatus(CaptureConfig.AES_DEVICE)
                        .build();
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue(), uploadConfig);
            } else {
                result = mFingerApi.uploadFeature(0, 0, featureType.getValue());
            }
            if (!result.isSuccess()) {
                log.postValue("[HOST SEARCH]\nFail\nupload template failed!\nCode : " + result.getCode());
                busy.postValue(false);
                return;
            }

            byte[] tempFeature = result.getData();


            int index = searchTemplates(tempFeature, mDiskTemplates.count(), mDiskTemplates.getAll());
            long timeEnd = System.currentTimeMillis();
            long captureTime;
            if (getImage.getData() != null && getImage.getData().time != 0L)
                captureTime = getImage.getData().time;
            else captureTime = getImageEndTime - start;
            if (index >= 0) {
                String id = mDiskTemplates.getId(index);
                log.postValue("[HOST SEARCH]\nSuccess\nUser Id : " + id + "\nCapture Time : " + captureTime + "ms\nSearch Time : " + (timeEnd - getImageEndTime) + "ms");
            } else {
                log.postValue("[HOST SEARCH]\nFailed\nThe finger is not enrolled\nCapture Time : " + captureTime + "ms\nSearch Time : " + (timeEnd - getImageEndTime) + "ms");
            }
            busy.postValue(false);
        });
    }

    private int compareTemplates(byte[] data, byte[] dataAnother) {
        if (hostFeatureType.getValue() == null) hostFeatureType.postValue(0);
        if (hostFeatureType.getValue() == 0) {
            Log.d(TAG, "compareTemplatesMIAIXS");
            return mFingerAlgAPI.compareTemplatesMIAIXS(data, dataAnother);
        } else if (hostFeatureType.getValue() == 1) {
            Log.d(TAG, "compareTemplatesISO");
            return mFingerAlgAPI.compareTemplatesISO(data, dataAnother);
        } else if (hostFeatureType.getValue() == 2) {
            Log.d(TAG, "compareTemplatesISO2011");
            return mFingerAlgAPI.compareTemplatesISO2011(data, dataAnother);
        } else if (hostFeatureType.getValue() == 3) {
            Log.d(TAG, "compareTemplatesANSI");
            return mFingerAlgAPI.compareTemplatesANSI(data, dataAnother);
        } else {
            Log.d(TAG, "compareTemplatesANSI2009");
            return mFingerAlgAPI.compareTemplatesANSI2009(data, dataAnother);
        }
    }

    private int createTemplate(byte[] data, int width, int height, byte[] newTemplate, int[] length) {
        if (hostFeatureType.getValue() == null) hostFeatureType.postValue(0);
        if (hostFeatureType.getValue() == 0) {
            Log.d(TAG, "createTemplateMIAIXS");
            return mFingerAlgAPI.createTemplateMIAIXS(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, length);
        } else if (hostFeatureType.getValue() == 1) {
            Log.d(TAG, "createTemplateISO");
            return mFingerAlgAPI.createTemplateISO(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, true, length);
        } else if (hostFeatureType.getValue() == 2) {
            Log.d(TAG, "createTemplateISO2011");
            return mFingerAlgAPI.createTemplateISO2011(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, true, length);
        } else if (hostFeatureType.getValue() == 3) {
            Log.d(TAG, "createTemplateANSI");
            return mFingerAlgAPI.createTemplateANSI(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, true, length);
        } else {
            Log.d(TAG, "createTemplateANSI2009");
            return mFingerAlgAPI.createTemplateANSI2009(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, length);
        }
    }

    private int createTemplate(int featureType, byte[] data, int width, int height, byte[] newTemplate, boolean ex, int[] length) {
        if (featureType == 0) {
            Log.d(TAG, "exportAsTemplate createTemplateMIAIXS");
            return mFingerAlgAPI.createTemplateMIAIXS(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, length);
        } else if (featureType == 1) {
            Log.d(TAG, "exportAsTemplate createTemplateISO");
            return mFingerAlgAPI.createTemplateISO(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, ex, length);
        } else if (featureType == 2) {
            Log.d(TAG, "exportAsTemplate createTemplateISO2011");
            return mFingerAlgAPI.createTemplateISO2011(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, ex, length);
        } else if (featureType == 3) {
            Log.d(TAG, "exportAsTemplate createTemplateANSI");
            return mFingerAlgAPI.createTemplateANSI(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, ex, length);
        } else {
            Log.d(TAG, "exportAsTemplate createTemplateANSI2009");
            return mFingerAlgAPI.createTemplateANSI2009(data, width, height, MIN_MINUTIAE_COUNT, newTemplate, length);
        }
    }

    private int searchTemplates(byte[] templateToSearch, int numberOfDbTemplates, byte[] arrayOfDbTemplates) {
        if (hostFeatureType.getValue() == null) hostFeatureType.postValue(0);
        if (hostFeatureType.getValue() == 0) {
            Log.d(TAG, "searchTemplatesMIAIXS");
            return mFingerAlgAPI.searchTemplatesMIAIXS(templateToSearch, numberOfDbTemplates, arrayOfDbTemplates);
        } else if (hostFeatureType.getValue() == 1) {
            Log.d(TAG, "searchTemplatesISO");
            return mFingerAlgAPI.searchTemplatesISO(templateToSearch, numberOfDbTemplates, arrayOfDbTemplates);
        } else if (hostFeatureType.getValue() == 2) {
            Log.d(TAG, "searchTemplatesISO2011");
            return mFingerAlgAPI.searchTemplatesISO2011(templateToSearch, numberOfDbTemplates, arrayOfDbTemplates);
        } else if (hostFeatureType.getValue() == 3) {
            Log.d(TAG, "searchTemplatesANSI");
            return mFingerAlgAPI.searchTemplatesANSI(templateToSearch, numberOfDbTemplates, arrayOfDbTemplates);
        } else {
            Log.d(TAG, "searchTemplatesANSI2009");
            return mFingerAlgAPI.searchTemplatesANSI2009(templateToSearch, numberOfDbTemplates, arrayOfDbTemplates);
        }
    }

    public void hostRemove() {
        String userIdValue = hostUserId.getValue();
        if (TextUtils.isEmpty(userIdValue)) {
            log.postValue("[HOST REMOVE]\nFail\nPlease input you id");
            return;
        }
        assert userIdValue != null;
        final String userId = userIdValue.trim();
        busy.postValue(true);
        boolean delete = mDiskTemplates.delete(userId);
        if (delete) {
            log.postValue("[HOST REMOVE]\nSuccess\nRemoved User Id: " + userId);
        } else {
            log.postValue("[HOST REMOVE]\nFailed\nNot found User Id: " + userId);
        }
        busy.postValue(false);
    }

    public void hostClear(String typeName) {
        executor.execute(() -> {
            mDiskTemplates.clear();
            log.postValue("[HOST CLEAR]\nSuccess\nCleared all " + typeName + " template");
        });
    }

    public void hostShowDB() {
        log.postValue("[HOST DB SHOW]\nSuccess\nEnrolled Users: " + mDiskTemplates.getIds());
    }

    public void changeAlgorithm(String typeName) {
        if (hostFeatureNameNow.equals(typeName)) return;
        hostFeatureNameNow = typeName;
        Log.d(TAG, "changeAlgorithm : " + typeName);
        File file = new File(mContext.getExternalFilesDir(null), typeName);
        if (!file.exists()) {
            if (!file.mkdirs()) {
                log.postValue("Init database error !");
                return;
            }
        }
        int templateCount = mDiskTemplates.refreshTemplatesFromFile(file.getAbsolutePath());
        if (templateCount >= 0) {
            log.postValue("Init database successful!\nFeatureType : " + typeName + "\nCount :" + templateCount + "/" + DiskTemplates.MAX_FINGER_COUNT + "\nFile location : " + file.getAbsolutePath());
        } else {
            log.postValue("Init database error !");
        }
    }

    public void reloadHostDb(String typeName) {
        File file = new File(mContext.getExternalFilesDir(null), typeName);
        if (!file.exists()) file.mkdirs();
        int count = mDiskTemplates.refreshTemplatesFromFile(file.getAbsolutePath());
        log.postValue("[HOST DB RELOAD]\nCount: " + count);
    }

    public void exportAsTemplate(int featureType, String featureTypeName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET TEMPLATE DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            byte[] template = new byte[DiskTemplates.TEMPLATE_LENGTH];
            int[] templateLength = new int[1];
            int result = createTemplate(featureType, templateMxImage.data, templateMxImage.width, templateMxImage.height, template, false, templateLength);
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/Template_" + featureTypeName + ".fmr";
                Log.d(TAG, "exportAsTemplate : " + filePath);
                String path = FileUtils.saveFile(filePath, template, templateLength[0]);
                log.postValue("[GET TEMPLATE DATA]\nSuccess\nFile Size : " + templateLength[0] + "\nFilePath : " + path);
            } else {
                log.postValue("[GET TEMPLATE DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void exportAsImage(int imageType, String imageName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET IMAGE DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            long result = -99999;
            byte[] imageData = new byte[0];
            int[] imageLen = new int[1];
            String suffix = "";
            long startTime = System.currentTimeMillis();
            if (imageType == 0) {
                //bmp
                suffix = ".bmp";
                imageData = new byte[templateMxImage.width * templateMxImage.height + 1087];
                result = mFingerAlgAPI.convertRawToBMP(templateMxImage.data, templateMxImage.width, templateMxImage.height, imageData);
                imageLen[0] = imageData.length;
            } else if (imageType == 1) {
                //raw
                suffix = ".raw";
                result = 0;
                imageData = templateMxImage.data;
                imageLen[0] = imageData.length;
            } else if (imageType == 2) {
                suffix = ".jpeg2000";
                imageData = new byte[templateMxImage.width * templateMxImage.height];
                Log.d(TAG, "compressJPEG2000 start");
                result = mFingerAlgAPI.compressJPEG2000(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        500, 10, imageData, imageLen);
                Log.d(TAG, "compressJPEG2000 end");
            } else if (imageType == 3) {
                suffix = ".wsq";
                imageData = new byte[templateMxImage.width * templateMxImage.height];
                result = mFingerAlgAPI.compressWSQ(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        500, 6, imageData, imageLen);
            }
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/Image_" + imageName + suffix;
                String path = FileUtils.saveFile(filePath, imageData, imageLen[0]);
                log.postValue("[GET IMAGE DATA]\nSuccess\nTime : " + (System.currentTimeMillis() - startTime) + "ms\nFile Size : " + imageLen[0] + "\nFilePath : " + path);
            } else {
                log.postValue("[GET IMAGE DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void exportAsFIRISO2005(int firType, String firName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET FIR DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            long result = -99999;
            byte[] firData = new byte[40 * 1024];
            int[] firLen = new int[1];
            long start = System.currentTimeMillis();
            long endTime = 0;
            if (firType == 0) {
                //jpeg2000
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIR(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_J2K, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            } else if (firType == 1) {
                //wsq
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIR(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_WSQ, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            }
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/FIR_" + firName + "(ISO2005).fir";
                String path = FileUtils.saveFile(filePath, firData, firLen[0]);
                log.postValue("[GET FIR DATA]\nSuccess\nFile Size : " + firLen[0] + "\nTime: " + (endTime - start) + "ms\nFilePath : " + path);
            } else {
                log.postValue("[GET FIR DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void exportAsFIRISO2011(int firType, String firName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET FIR DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            long result = -99999;
            byte[] firData = new byte[40 * 1024];
            int[] firLen = new int[1];
            long start = System.currentTimeMillis();
            long endTime = 0;
            if (firType == 0) {
                //jpeg2000
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIR2011(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_J2K, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            } else if (firType == 1) {
                //wsq
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIR2011(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_WSQ, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            }
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/FIR_" + firName + "(ISO2011).fir";
                String path = FileUtils.saveFile(filePath, firData, firLen[0]);
                log.postValue("[GET FIR DATA]\nSuccess\nFile Size : " + firLen[0] + "\nTime: " + (endTime - start) + "ms\nFilePath : " + path);
            } else {
                log.postValue("[GET FIR DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void exportAsFIRANSI2004(int firType, String firName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET FIR DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            long result = -99999;
            byte[] firData = new byte[40 * 1024];
            int[] firLen = new int[1];
            long start = System.currentTimeMillis();
            long endTime = 0;
            if (firType == 0) {
                //jpeg2000
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIRANSI2004(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_J2K, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            } else if (firType == 1) {
                //wsq
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIRANSI2004(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_WSQ, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            }
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/FIR_" + firName + "(ANSI2004).fir";
                String path = FileUtils.saveFile(filePath, firData, firLen[0]);
                log.postValue("[GET FIR DATA]\nSuccess\nFile Size : " + firLen[0] + "\nTime: " + (endTime - start) + "ms\nFilePath : " + path);
            } else {
                log.postValue("[GET FIR DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void exportAsFIRANSI2009(int firType, String firName) {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[GET FIR DATA]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            long result = -99999;
            byte[] firData = new byte[40 * 1024];
            int[] firLen = new int[1];
            long start = System.currentTimeMillis();
            long endTime = 0;
            if (firType == 0) {
                //jpeg2000
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIRANSI2009(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_J2K, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            } else if (firType == 1) {
                //wsq
                //Compressed ratio [5, 15]
                result = mFingerAlgAPI.makeFIRANSI2009(templateMxImage.data, templateMxImage.width, templateMxImage.height,
                        ISOANSI.TYPE_WSQ, 6, firData, firLen);
                endTime = System.currentTimeMillis();
            }
            if (result == 0) {
                File file = new File(mContext.getExternalFilesDir(null), "EXPORT");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/FIR_" + firName + "(ANSI2009).fir";
                String path = FileUtils.saveFile(filePath, firData, firLen[0]);
                log.postValue("[GET FIR DATA]\nSuccess\nFile Size : " + firLen[0] + "\nTime: " + (endTime - start) + "ms\nFilePath : " + path);
            } else {
                log.postValue("[GET FIR DATA]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    public void nfiq() {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[NFIQ]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            Log.d(TAG, "width: " + templateMxImage.width + " height: " + templateMxImage.height);
            int nfiq = mFingerAlgAPI.getNFIQ(templateMxImage.data, templateMxImage.width, templateMxImage.height);
            if (nfiq >= 1 && nfiq <= 5) {
                String[] NFIQLevel = {"excellent", "veryGood", "good", "fair", "poor"};
                log.postValue("[NFIQ]\nSuccess\nCurrent image's NFIQ  : " + NFIQLevel[nfiq - 1] + " (" + nfiq + ")");
            } else {
                log.postValue("[NFIQ]\nFailed\nCode : " + nfiq);
            }
            busy.postValue(false);
        });
    }

    public void minutiae() {
        log.setValue(null);
        if (templateMxImage == null) {
            log.postValue("[MINUTAE]\nFailed\nPlease get image at first !");
            return;
        }
        executor.execute(() -> {
            busy.postValue(true);
            byte[] img2 = new byte[templateMxImage.data.length * 3];
            System.arraycopy(templateMxImage.data, 0, img2, 0, templateMxImage.data.length);
            int result = mFingerAlgAPI.drawPointImg(img2, templateMxImage.width, templateMxImage.height);
            if (result == 0) {
                byte[] imageDate = new byte[img2.length + 1078];
                int raw2Bmp = mFingerAlgAPI.convertRawToBMPRGB(img2, templateMxImage.width, templateMxImage.height, imageDate);
                Bitmap bitmap = BitmapFactory.decodeByteArray(imageDate, 0, imageDate.length);
                bm.postValue(bitmap);
                templateMxImage = null;
                log.postValue("[MINUTAE]\nSuccess");
            } else {
                log.postValue("[MINUTAE]\nFailed\nCode : " + result);
            }
            busy.postValue(false);
        });
    }

    //GenerateKeyPair
    public void generateKeyPair1() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.genRSAKeyAir(1);
            if (result.isSuccess()) {
                log.postValue("[GENERATE KEY PAIR]\nSuccess");
            } else {
                log.postValue(transform("[GENERATE KEY PAIR]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void readFtm() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> result = mFingerApi.readFTM();
            if (result.isSuccess()) {
                log.postValue("[READ FTM]\nSuccess\nFileContentLength : " + result.getData().length);
            } else {
                log.postValue(transform("[READ FTM]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    private static final int CIPER_CAPCITY = 5 * 1024;

    public void mosipGetDeviceInfo() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            try {
                String currentPath = mContext.getExternalFilesDir(null).getPath();
                String FTMX509Path = currentPath + "/mosip/mosip_ftm/mosip_ftm.cer";
                String DEVX509Path = currentPath + "/mosip/mosip_dev/mosip_dev.cer";
                File ftmFile = new File(FTMX509Path);
                File devFile = new File(DEVX509Path);
                if (!ftmFile.exists() || !devFile.exists()) {
                    log.postValue("[MOSIP DEVICE INFO]\nFailed\nmosip_ftm.cer or mosip_dev.cer does not exist");
                    busy.postValue(false);
                    return;
                }
                byte[] FTMX509Data = RSAEncrypt.ReadData(FTMX509Path);
                byte[] DEVX509Data = RSAEncrypt.ReadData(DEVX509Path);
                byte[] DEVX509Be64 = new byte[CIPER_CAPCITY * 2];
                byte[] FTMX509Be64 = new byte[CIPER_CAPCITY * 2];
                //获取证书信息头
                int headerDev = getHeaderfromCertL1(DEVX509Data, DEVX509Be64);
                int headerFtm = getHeaderfromCertL1(FTMX509Data, FTMX509Be64);
                if (headerDev <= 0 || headerFtm <= 0) {
                    log.postValue("[MOSIP DEVICE INFO]\nFailed\nFailed to get certificate information header");
                    busy.postValue(false);
                    return;
                }

                MXDeviceInfo deviceInfo = new MXDeviceInfo();
                deviceInfo.setServiceStatus("Ready");
                deviceInfo.setMdsVersion("0.9.5.1");
                deviceInfo.setPurpose("Auth");
                deviceInfo.setCertificationLevel("L1");
                deviceInfo.setEnvironment("Staging");
                deviceInfo.setSpecVersion("1.0");
                deviceInfo.setRequestType("http://127.0.0.1:4501/");
                deviceInfo.setFwVersion("SM-92M-S-V1.0");
                deviceInfo.setDeviceSubId("1");
                deviceInfo.setDeviceInfoHeader(removeSurplus(new String(DEVX509Be64).trim()));

                MXDigitalid digitalid = new MXDigitalid();
                digitalid.setTimeStamp("2021-07-14T08:56:43.275+08:00");
                digitalid.setDeviceSubType("Single");
                digitalid.setType("Finger");
                digitalid.setDeviceProvider("NPrime");
                digitalid.setDeviceProviderID("Provider_4");
                digitalid.setDigitalIDHeader(removeSurplus(new String(FTMX509Be64).trim()));
                MxResult<byte[]> deviceInfoResult = mFingerApi.mxGetDeviceInfo(deviceInfo, digitalid);
                if (!deviceInfoResult.isSuccess()) {
                    log.postValue(transform("[MOSIP DEVICE INFO]\nFailed", deviceInfoResult));
                    busy.postValue(false);
                    return;
                }
                File file = new File(mContext.getExternalFilesDir(null), "MOSIP");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/DeviceInfo.dat";
                Log.d(TAG, "export DeviceInfo.dat : " + filePath);
                String path = FileUtils.saveFile(filePath, deviceInfoResult.getData(), deviceInfoResult.getData().length);
                log.postValue("[MOSIP DEVICE INFO]\nSuccess\nFilePath : " + path);

            } catch (Exception e) {
                e.printStackTrace();
            }
            busy.postValue(false);
        });
    }

    private int getHeaderfromCertL1(byte[] certData, byte[] pOutPut) {
        String strData = new String(certData).replace("-----BEGIN CERTIFICATE-----\n", "")
                .replace("-----END CERTIFICATE-----\n", "")
                .replace("\n", "");
        strData = String.format("{\"alg\":\"RS256\",\"typ\":\"JWT\",\"x5c\":[\"%s\"]}", strData);
        return JBase64.getEncoder().encode(strData.getBytes(StandardCharsets.UTF_8), pOutPut);
    }

    private String removeSurplus(String obj) {
        Pattern pattern = Pattern.compile("([^\u0000]*)");
        Matcher matcher = pattern.matcher(obj);
        if (matcher.find(0)) {
            return new String(matcher.group(1).getBytes(StandardCharsets.UTF_8));
        }
        return obj;
    }

    public void captureCompressEncryptAndSign() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            try {
                String currentPath = mContext.getExternalFilesDir(null).getPath();

                String FTMX509Path = currentPath + "/mosip/mosip_ftm/mosip_ftm.cer";
                String DEVX509Path = currentPath + "/mosip/mosip_dev/mosip_dev.cer";
                File ftmFile = new File(FTMX509Path);
                File devFile = new File(DEVX509Path);
                if (!ftmFile.exists() || !devFile.exists()) {
                    log.postValue("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed\nmosip_ftm.cer or mosip_dev.cer does not exist");
                    busy.postValue(false);
                    return;
                }
                byte[] FTMX509Data = RSAEncrypt.ReadData(FTMX509Path);
                byte[] DEVX509Data = RSAEncrypt.ReadData(DEVX509Path);
                byte[] DEVX509Be64 = new byte[CIPER_CAPCITY * 2];
                byte[] FTMX509Be64 = new byte[CIPER_CAPCITY * 2];
                //获取证书信息头
                int headerDev = getHeaderfromCertL1(DEVX509Data, DEVX509Be64);
                int headerFtm = getHeaderfromCertL1(FTMX509Data, FTMX509Be64);
                if (headerDev <= 0 || headerFtm <= 0) {
                    log.postValue("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed\nFailed to get certificate information header");
                    busy.postValue(false);
                    return;
                }

                //FTMX509path
                String MosipX509Path = currentPath + "/mosip/mosip-public-key.cer";
                File mosipX509File = new File(MosipX509Path);
                if (!mosipX509File.exists()) {
                    log.postValue("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed\nX509 certificate does not exist");
                    busy.postValue(false);
                    return;
                }
                //读取数据
                int lRV = -1;
                byte[] MosipX509Data = RSAEncrypt.ReadData(MosipX509Path);
                byte[] MosipX509Be64 = new byte[CIPER_CAPCITY];
                lRV = JBase64.getEncoder().encode(MosipX509Data, MosipX509Be64);
                if (lRV <= 0) {
                    log.postValue("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed\nBase64 failed");
                    busy.postValue(false);
                    return;
                }
                CaptureRequest captureRequest = new CaptureRequest();
                captureRequest.setEnv("Developer");
                captureRequest.setPurpose("Auth");
                captureRequest.setSpecVersion("0.9.5");
                captureRequest.setTimeOut(10000);
                captureRequest.setCaptureTime("2021-03-01T06:31:14.68356Z");
                captureRequest.setTransactionId("1614580274683");
                captureRequest.setDomainUri("default");
                captureRequest.setTimeStamp("2021-04-12T19:06:43.275+08:00");
                String str_FTMX509Be64 = new String(FTMX509Be64).trim();
                captureRequest.setFtmCertHeader(removeSurplus(str_FTMX509Be64));
                captureRequest.setDeviceCertHeader(removeSurplus(new String(DEVX509Be64).trim()));
                captureRequest.setMosipEncryptCert(removeSurplus(new String(MosipX509Be64).trim()));
                captureRequest.setDeviceServiceVersion("DeviceServiceVersion");

                CaptureDetail captureDetail = new CaptureDetail();
                captureDetail.setType("Finger");
                captureDetail.setBioSubType("Left IndexFinger");
                captureDetail.setRequestedScore(40);
                captureDetail.setDeviceSubId("1");
                MxResult<String> serialNumber = mFingerApi.getDeviceSerialNumber();
                if (!serialNumber.isSuccess()) {
                    log.postValue(transform("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed", serialNumber));
                    busy.postValue(false);
                    return;
                }
                captureDetail.setDeviceId(serialNumber.getData());
                captureDetail.setPreviousHash("E3B0C44298FC1C149AFBF4C8996FB92427AE41E4649B934CA495991B7852B855");

                MXDigitalid digitalid = new MXDigitalid();
                digitalid.setTimeStamp("2021-07-14T08:56:43.275+08:00");
                digitalid.setDeviceSubType("Single");
                digitalid.setType("Finger");
                digitalid.setDeviceProvider("NPrime");
                digitalid.setDeviceProviderID("Provider_4");
                digitalid.setDigitalIDHeader(removeSurplus(str_FTMX509Be64));

                MxResult<byte[]> result = mFingerApi.mxCaptureCompressEncryptAndSign(mContext,
                        captureRequest, captureDetail, digitalid);
                if (!result.isSuccess()) {
                    log.postValue(transform("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nFailed", serialNumber));
                    busy.postValue(false);
                    return;
                }

                File file = new File(mContext.getExternalFilesDir(null), "MOSIP");
                if (!file.exists()) file.mkdirs();
                String filePath = file.getAbsolutePath() + "/strfinalBiometricData.dat";
                String path = FileUtils.saveFile(filePath, result.getData(), result.getData().length);
                log.postValue("[CAPTURE COMPRESS ENCRYPT AND SIGN]\nSuccess\nFilePath : " + path);
            } catch (Exception e) {
                e.printStackTrace();
            }
            busy.postValue(false);
        });

    }

    public void cancelCaptureExtractSignEncrypt() {
        ((FingerApiUsbWrapper) mFingerApi).cancelCapture();
        pidDataStatus.setValue(false);
    }

    public void captureExtractSignEncrypt() {
        log.setValue(null);
        if (this.fType.getValue() == null || this.fType.getValue() < 0) {
            log.setValue("[L1 Capture]\nFail\nPlease select fType");
            return;
        }
        String fType = fTypeValue[this.fType.getValue()];
        if (this.fCount.getValue() == null || this.fCount.getValue() < 0) {
            log.setValue("[L1 Capture]\nFail\nPlease input fType");
            return;
        }
        int fCount = this.fCount.getValue();
        if (fCount < 1 || fCount > 10) {
            log.setValue("[L1 Capture]\nFail\nfCount must be 1 ~ 10");
            return;
        }
        if (this.fTimeout.getValue() == null || this.fTimeout.getValue() < 0) {
            log.setValue("[L1 Capture]\nFail\nPlease input Timeout");
            return;
        }
        int fTimeout = this.fTimeout.getValue();
        if ((fType.equals("FIR")) || (fType.equals("1"))) {
            if (fTimeout < 120 * fCount) {
                log.setValue("[L1 Capture]\nFail\nTimeout greater than fCount * 120");
                return;
            }
        } else {
            if (fTimeout < 6 * fCount) {
                log.setValue("[L1 Capture]\nFail\nTimeout greater than fCount * 6");
                return;
            }
        }
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<String> deviceInfoResult = mFingerApi.getDeviceInfo();
            if (!deviceInfoResult.isSuccess() || deviceInfoResult.getData().isEmpty()) {
                log.postValue(transform("[L1 Capture]\nFail\nGet Manufacturer Info Code : ", deviceInfoResult));
                busy.postValue(false);
                pidDataStatus.postValue(false);
                return;
            }
            String deviceInfo = deviceInfoResult.getData().substring(0, deviceInfoResult.getData().indexOf("-V3"));
            Log.d(TAG, "Model: " + deviceInfo);
            PidOptions pidOptions = new PidOptions();
            RdsInfo rdsInfo = new RdsInfo();

            pidOptions.setfCount(fCount);
            pidOptions.setfType(fType.getBytes());
            pidOptions.setPosh("UNKNOWN".getBytes());
            pidOptions.setFormat("XML".getBytes());
            pidOptions.setDemo(null);
            pidOptions.setTimeout(fTimeout * 1000);
            pidOptions.setOtp(null);
            pidOptions.setPidVersion("2.0".getBytes());
            pidOptions.setPidOptionVersion("1.0".getBytes());

            rdsInfo.setDpId("FINGER".getBytes());
            rdsInfo.setModelId(deviceInfo.getBytes());
            rdsInfo.setRdsId("FINGER".getBytes());
            rdsInfo.setRdsVer("1.0.0".getBytes());

            MxResult<byte[]> deviceUUID = ((FingerApiUsbWrapper) mFingerApi).getDeviceUUID();
            if (!deviceUUID.isSuccess()) {
                Log.d(TAG, "GetDeviceUniqueCode failed code: " + deviceUUID.getCode() + " sw1: " + deviceUUID.getSw1());
                log.postValue(transform("[L1 Capture]\nFail\nGet Device Unique Code : ", deviceUUID));
                busy.postValue(false);
                pidDataStatus.postValue(false);
                return;
            }
            rdsInfo.setDeviceCode(deviceUUID.getData());
            SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
            Date curDate = new Date(System.currentTimeMillis());
            String strCurDate = formatter.format(curDate);
            pidOptions.setSzTimeStamp(strCurDate.getBytes());

            InputStream is = this.getClass().getResourceAsStream("l1/UIDAI_CERT_STAGING.cer");
            assert is != null;
            byte[] cert = input2byte(is);
            try {
                is.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
            byte[] rsaPublicKey514 = GetX509PubKey.ExtractPubKey(cert, cert.length);
            if (rsaPublicKey514.length != 514) {
                Log.d(TAG, "rsaPublicKey514.length = " + rsaPublicKey514.length);
                log.postValue("[L1 Capture]\nFail\nRSA Public Key Length Error");
                busy.postValue(false);
                pidDataStatus.postValue(false);
                return;
            }
            pidOptions.setRsaPublicKey514(rsaPublicKey514);
            pidOptions.setRsaPublicKey514Len(514);

            String ci = GetX509PubKey.ExtractExpirationDate(cert, cert.length);
            pidOptions.setCi(ci.getBytes());
            Log.d(TAG, "ci=" + ci);

            long startTime = System.currentTimeMillis();
            pidDataStatus.postValue(true);
            MxResult<byte[]> captureExtractSignEncrypt = ((FingerApiUsbWrapper) mFingerApi).captureExtractSignEncrypt(pidOptions, rdsInfo);
            if (!captureExtractSignEncrypt.isSuccess()) {
                if (captureExtractSignEncrypt.getCode() == MxErrorCode.CANCEL_CAPTURE_ERROR.getCode()) {
                    log.postValue("[L1 Capture]\nFail\nCancel operation");
                } else if (captureExtractSignEncrypt.getCode() == MxErrorCode.ACQUISITION_TIMEOUT.getCode() ||
                        captureExtractSignEncrypt.getSw1() == 0x21) {
                    log.postValue("[L1 Capture]\nFail\nTimeout");
                } else {
                    log.postValue(transform("[L1 Capture]\nFail\nCode : ", captureExtractSignEncrypt));
                }
                busy.postValue(false);
                pidDataStatus.postValue(false);
                return;
            }
            long endTime = System.currentTimeMillis();
            File file = new File(mContext.getExternalFilesDir(null), "L1");
            if (!file.exists()) file.mkdirs();
            String filePath = file.getAbsolutePath() + "/PidData.xml";
            String path = FileUtils.saveFile(filePath, captureExtractSignEncrypt.getData(), captureExtractSignEncrypt.getData().length);
            log.postValue("[L1 Capture]\nSuccess\nTime : " + (endTime - startTime) + "ms\nFilePath : " + path);
            busy.postValue(false);
            pidDataStatus.postValue(false);
        });
    }

    private byte[] input2byte(InputStream inStream) {
        ByteArrayOutputStream swapStream = new ByteArrayOutputStream();
        byte[] buff = new byte[100];
        int rc = 0;
        try {
            while ((rc = inStream.read(buff, 0, 100)) > 0) {
                swapStream.write(buff, 0, rc);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return swapStream.toByteArray();
    }

    public void base64Encode() {
        int dataLen = 2048;
        if (securityDataLen.getValue() != null) {
            dataLen = securityDataLen.getValue();
        }
        if (dataLen < 1 || dataLen > 2048) {
            log.postValue("[Encode Base64]\nFailed\nData Length must be 1 ~ 2048");
            return;
        }
        busy.setValue(true);
        log.setValue(null);
        int finalDataLen = dataLen;
        executor.execute(() -> {
            byte[] inputData = new byte[finalDataLen];
            for (int i = 0; i < finalDataLen; i++) {
                inputData[i] = (byte) i;
            }
            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).base64Encode(inputData, inputData.length);
            busy.postValue(false);
            if (!result.isSuccess()) {
                log.postValue(transform("[Encode Base64]\nFailed", result));
                return;
            }
            log.postValue("[Encode Base64]\nSuccess\n" + new String(result.getData()));
        });
    }

    public void generateDigest() {
        int dataLen = 2048;
        if (securityDataLen.getValue() != null) {
            dataLen = securityDataLen.getValue();
        }
        if (dataLen < 1 || dataLen > 307200) {
            log.postValue("[Digest]\nFailed\nData Length must be 1 ~ 307200");
            return;
        }
        busy.setValue(true);
        log.setValue(null);
        int finalDataLen = dataLen;
        executor.execute(() -> {
            byte[] inputData = new byte[finalDataLen];
            for (int i = 0; i < finalDataLen; i++) {
                inputData[i] = (byte) i;
            }
            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).generateDigest((byte) 0, inputData, inputData.length);
            busy.postValue(false);
            if (!result.isSuccess()) {
                log.postValue(transform("[Digest]\nFailed", result));
                return;
            }
            log.postValue("[Digest]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
        });
    }

    private String hex2str(byte[] hex) {
        StringBuilder sb = new StringBuilder();
        for (byte b : hex) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString();
    }

    public void genRSAKeyPair() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.genRSAKeyPair(0);
            if (result.isSuccess()) {
                log.postValue("[GENERATE RSA KEY PAIR]\nSuccess");
            } else {
                log.postValue(transform("[GENERATE RSA KEY PAIR]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void outRSAPublicKey() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> result = mFingerApi.outRSAPublicKey(0);
            if (result.isSuccess()) {
                log.postValue("[GET RSA PUBLIC KEY]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[GET RSA PUBLIC KEY]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void digitalSignatureRsa2048WithSha256() {
        int dataLen = 2048;
        if (securityDataLen.getValue() != null) {
            dataLen = securityDataLen.getValue();
        }
        if (dataLen < 1 || dataLen > 307200) {
            log.postValue("[Sign With SHA256]\nFailed\nData Length must be 1 ~ 307200");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        int finalDataLen = dataLen;
        executor.execute(() -> {
            byte[] inputData = new byte[finalDataLen];
            for (int i = 0; i < finalDataLen; i++) {
                inputData[i] = (byte) i;
            }
            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).digitalSignatureRSA2048withSHA256((byte) 0, inputData, inputData.length);
            if (result.isSuccess()) {
                log.postValue("[Sign With SHA256]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Sign With SHA256]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void getRandomData() {
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).getRandomData(21, false);
            if (result.isSuccess()) {
                log.postValue("[Random Data]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Random Data]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void aesGcmNoPaddingEncryption() {
        int dataLen = 2048;
        if (securityDataLen.getValue() != null) {
            dataLen = securityDataLen.getValue();
        }
        if (dataLen < 1 || dataLen > 307200) {
            log.postValue("[Symmetry Encrypt]\nFailed\nData Length must be 1 ~ 307200");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        int finalDataLen = dataLen;
        executor.execute(() -> {
            byte[] inputData = new byte[finalDataLen];
            for (int i = 0; i < finalDataLen; i++) {
                inputData[i] = (byte) i;
            }
            byte[] key = new byte[32];
            int keyLen = 32;
            for (int i = 0; i < keyLen; i++) {
                key[i] = (byte) i;
            }
            byte[] iv = new byte[12];
            int ivDataLen = 12;
            for (int i = 0; i < ivDataLen; i++) {
                iv[i] = (byte) i;
            }
            byte[] aad = new byte[16];
            int aadDataLen = 16;
            for (int i = 0; i < aadDataLen; i++) {
                aad[i] = (byte) i;
            }

            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).aesGcmNoPaddingEncryption(key, keyLen,
                    inputData, inputData.length, iv, ivDataLen, aad, aadDataLen);
            if (result.isSuccess()) {
                aesGcmNoPaddingEncryptionData = result.getData();
                log.postValue("[Symmetry Encrypt]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Symmetry Encrypt]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void aesGcmNoPaddingDecryption() {
        if (aesGcmNoPaddingEncryptionData == null) {
            log.setValue("[Symmetry Decryption]\nFailed\nPlease execute Symmetry Encrypt first");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            byte[] key = new byte[32];
            int keyLen = 32;
            for (int i = 0; i < keyLen; i++) {
                key[i] = (byte) i;
            }
            byte[] iv = new byte[12];
            int ivDataLen = 12;
            for (int i = 0; i < ivDataLen; i++) {
                iv[i] = (byte) i;
            }
            byte[] aad = new byte[16];
            int aadDataLen = 16;
            for (int i = 0; i < aadDataLen; i++) {
                aad[i] = (byte) i;
            }

            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).aesGcmNoPaddingDecryption(key, keyLen,
                    aesGcmNoPaddingEncryptionData, aesGcmNoPaddingEncryptionData.length,
                    iv, ivDataLen, aad, aadDataLen);
            if (result.isSuccess()) {
                log.postValue("[Symmetry Decryption]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Symmetry Decryption]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void asymmetricEncryptionX509() {
        InputStream is = this.getClass().getResourceAsStream("l1/TBSDeviceKey-public.cer");  //X509.cer TBSDeviceKey-public.cer
        assert is != null;
        byte[] x509CertificateData = input2byte(is);
        try {
            is.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> random = ((FingerApiUsbWrapper) mFingerApi).getRandomData(0x20, false);
            if (!random.isSuccess()) {
                log.postValue(transform("[Asymmetric Encryption X509]\nRandom Data Failed", random));
            }

            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).asymmetricEncryptionX509(x509CertificateData, x509CertificateData.length,
                    random.getData(), random.getData().length);
            if (result.isSuccess()) {
                log.postValue("[Asymmetric Encryption X509]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Asymmetric Encryption X509]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void signData() {
        int dataLen = 0;
        if (securityDataLen.getValue() != null) {
            dataLen = securityDataLen.getValue();
        }
        if (dataLen < 1 || dataLen > 245) {
            log.postValue("[Sign Data]\nFailed\nData Length must be 1 ~ 245");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        int finalDataLen = dataLen;
        executor.execute(() -> {
            byte[] inputData = new byte[finalDataLen];
            for (int i = 0; i < finalDataLen; i++) {
                inputData[i] = (byte) i;
            }
            MxResult<byte[]> result = mFingerApi.signData((byte) 0, inputData.length, inputData);
            if (result.isSuccess()) {
                log.postValue("[Sign Data]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
            } else {
                log.postValue(transform("[Sign Data]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void deleteFileFromDevice() {
        if (fileType.getValue() == null) return;
        int type = fileType.getValue();
        if (type > 3) type = type + 7;
        Log.d(TAG, "deleteFileFromDevice FileType : " + type);
        int finalType = type;
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<Boolean> result = mFingerApi.deleteFileFromDevice(finalType);
            if (result.isSuccess()) {
                log.postValue("[Delete File From Device]\nSuccess");
            } else {
                log.postValue(transform("[Delete File From Device]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void writeFileToDevice() {
        if (fileType.getValue() == null) return;
        int type = fileType.getValue();
        if (type > 3) type = type + 7;
        Log.d(TAG, "writeFileToDevice FileType : " + type);
        int finalType = type;
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            byte[] fileContent = new byte[4096];
            int fileContentLen = 4096;
            for (int i = 0; i < fileContentLen; i++) {
                fileContent[i] = (byte) (0x30 + i);
            }
            for (int i = 0; i < 64; i++) {
                fileContent[128 + i] = (byte) finalType;
            }

            MxResult<Boolean> result = mFingerApi.writeFileToDevice(finalType, fileContentLen, fileContent);
            if (result.isSuccess()) {
                log.postValue("[Write File To Device]\nSuccess");
            } else {
                log.postValue(transform("[Write File To Device]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void readFileFromDevice() {
        if (fileType.getValue() == null) return;
        int type = fileType.getValue();
        if (type > 3) type = type + 7;
        Log.d(TAG, "readFileFromDevice FileType : " + type);
        int finalType = type;
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> result = mFingerApi.readFileFromDevice(finalType);
            if (result.isSuccess()) {
                if (result.getData().length > 0) {
                    log.postValue("[Read File To Device]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
                } else {
                    log.postValue("[Read File To Device]\nSuccess\nSize : 0");
                }
            } else {
                log.postValue(transform("[Read File To Device]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void deleteData() {
        if (this.location.getValue() == null) {
            log.postValue("[Delete Data]\nFailed\nPlease enter the Location ID first");
            return;
        }
        int location = this.location.getValue();
        Log.d(TAG, "deleteData location: " + location);
        if (location <= 0 || location > 128) {
            log.postValue("[Delete Data]\nFailed\nLocation ID must be 1 ~ 128");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<Boolean> result = ((FingerApiUsbWrapper) mFingerApi).deleteData(location);
            if (result.isSuccess()) {
                log.postValue("[Delete Data]\nSuccess");
            } else {
                log.postValue(transform("[Delete Data]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void writeData() {
        if (this.location.getValue() == null) {
            log.postValue("[Write Data]\nFailed\nPlease enter the Location ID first");
            return;
        }
        int location = this.location.getValue();
        Log.d(TAG, "writeData location: " + location);
        if (location <= 0 || location > 128) {
            log.postValue("[Write Data]\nFailed\nLocation ID must be 1 ~ 128");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            int fileContentLen = 2048;
            byte[] fileContent = new byte[fileContentLen];
            for (int i = 0; i < fileContentLen; i++) {
                fileContent[i] = (byte) (0x30 + i);
            }
            for (int i = 0; i < 64; i++) {
                fileContent[128 + i] = (byte) location;
            }

            MxResult<Boolean> result = ((FingerApiUsbWrapper) mFingerApi).writeData(location, fileContent, fileContentLen);
            if (result.isSuccess()) {
                log.postValue("[Write Data]\nSuccess");
            } else {
                log.postValue(transform("[Write Data]\nFailed", result));
            }
            busy.postValue(false);
        });
    }

    public void readData() {
        if (this.location.getValue() == null) {
            log.postValue("[Read Data]\nFailed\nPlease enter the Location ID first");
            return;
        }
        int location = this.location.getValue();
        Log.d(TAG, "read location: " + location);
        if (location <= 0 || location > 128) {
            log.postValue("[Read Data]\nFailed\nLocation ID must be 1 ~ 128");
            return;
        }
        log.setValue(null);
        busy.setValue(true);
        executor.execute(() -> {
            MxResult<byte[]> result = ((FingerApiUsbWrapper) mFingerApi).readData(location);
            if (result.isSuccess()) {
                if (result.getData().length > 0) {
                    log.postValue("[Read Data]\nSuccess\nSize : " + result.getData().length + "\n" + hex2str(result.getData()));
                } else {
                    log.postValue("[Read Data]\nSuccess\nSize : 0");
                }
            } else {
                log.postValue(transform("[Read Data]\nFailed", result));
            }
            busy.postValue(false);
        });
    }
}