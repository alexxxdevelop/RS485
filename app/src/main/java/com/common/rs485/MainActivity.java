package com.common.rs485;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import com.common.apiutil.ResultCode;
import com.common.CommonConstants;
import com.common.apiutil.pos.RS232Reader;
import com.common.apiutil.pos.RS485Reader;
import com.common.callback.IRSReaderListener;
import com.common.rs485.R;

import java.lang.reflect.Field;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Objects;

public class MainActivity extends Activity {

    //UI
    private Spinner spinnerAddress;
    private Spinner mSpRS485Type;
    private Spinner spinnerBaud;
    private TextView mTvRS485drct;
    private EditText mRS485recv;
    private EditText mRS485send;

    // Address
    private ArrayAdapter<String> mAddressAdapter;
    private String mAddress = "0x21";

    // RS485Type
    private ArrayAdapter<String> mRS485TypeAdapter;
    private final HashMap<String, String> mRS485TypeHashMap = new HashMap<>();
    private int mRS485Type = CommonConstants.RS485Type.RS485_1;

    // Baud
    private ArrayAdapter<Integer> mBaudAdapter;
    private int mBaudIndex = -1;

    private RS485Reader mRS485Reader;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_main);

        initView();

        mRS485Reader = new RS485Reader(this);

        mRS485Reader.setRSReaderListener(rs485listener);

        setReceiveMode();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        mRS485Reader.rsDestroy();
    }

    private void initView() {
        spinnerAddress = findViewById(R.id.spinner_address);
        String[] address_array={ "0x01", "0x21", "0x41", "0x61", "0x81", "0xA1", "0xC1", "0xE1" };
        mAddressAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, address_array);
        mAddressAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAddress.setAdapter(mAddressAdapter);
        spinnerAddress.setSelection(1);
        mAddress = "21";
        spinnerAddress.setOnItemSelectedListener(spinnerAddressListener);

        mSpRS485Type = findViewById(R.id.spinner_rs485num);
        mSpRS485Type.setSelection(0);
        mRS485TypeAdapter = generateAdapterFromClass("com.common.CommonConstants$RS485Type", mRS485TypeHashMap);
        mSpRS485Type.setAdapter(mRS485TypeAdapter);
        mRS485TypeAdapter.notifyDataSetChanged();
        mSpRS485Type.setOnItemSelectedListener(spinnerRS485Listener);

        spinnerBaud = findViewById(R.id.spinner_baud);
        Integer[] baud_array={9600,19200,38400,57600,115200,230400,460800,500000,576000,921600,1000000};
        mBaudAdapter = new ArrayAdapter<Integer>(this, android.R.layout.simple_spinner_item,baud_array);
        mBaudAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerBaud.setAdapter(mBaudAdapter);
        spinnerBaud.setSelection(1);
        mBaudIndex = 1;
        spinnerBaud.setOnItemSelectedListener(spnBaudListener);

        mRS485recv = findViewById(R.id.ev_rs485recv);
        mRS485send = findViewById(R.id.ev_rs485send);
        mTvRS485drct = findViewById(R.id.tv_rs485drct);

//        int baud = mBaudAdapter.getItem(mBaudIndex);
//        String msg = String.format(Locale.getDefault(), "%s : %d",
//                getString(R.string.baud_rate), baud);
//        ((TextView) findViewById(R.id.tv_show_baud)).setText(msg);
    }

    private AdapterView.OnItemSelectedListener spinnerAddressListener = new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            mAddress = mAddressAdapter.getItem(position).replace("0x", "");
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {

        }
    };

    private AdapterView.OnItemSelectedListener spinnerRS485Listener = new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
            String name = mRS485TypeAdapter.getItem(position);
            String value = mRS485TypeHashMap.get(name);
            mRS485Type = Integer.parseInt(value == null ? String.valueOf(CommonConstants.RS485Type.RS485_1) : value);

            mRS485Reader.rsDestroy();
            int baud = mBaudAdapter.getItem(mBaudIndex);
            int ret = mRS485Reader.rsOpen(mRS485Type, baud);
            if (ret != ResultCode.SUCCESS) {
                Toast.makeText(MainActivity.this, getString(R.string.fail_test), Toast.LENGTH_SHORT).show();
            }else{
                mRS485Reader.setRSReaderListener(rs485listener);
            }
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {

        }
    };

    private AdapterView.OnItemSelectedListener spnBaudListener = new AdapterView.OnItemSelectedListener() {
        @Override
        public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {

            mBaudIndex = position;
            int baud = mBaudAdapter.getItem(mBaudIndex);
            mRS485Reader.rsDestroy();

            mRS485Reader.rsOpen(mRS485Type, baud);
        }

        @Override
        public void onNothingSelected(AdapterView<?> parent) {

        }
    };

    private static String toAsciiString(byte[] data) {

        if (data == null) {
            return null;
        }
        StringBuffer buffer = new StringBuffer();
        char[] tChar = new char[data.length];
        for (int i = 0; i < data.length; i++) {

            if (data[i] == 0x0A || data[i] == 0x0D) {
                tChar[i] = ';';
            } else {
                tChar[i] = (char) data[i];
            }
        }
        buffer.append(tChar);
        return buffer.toString();
    }

    public static String bin2hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X ", b));
        }
        return sb.toString().trim(); // убираем последний пробел
    }

    /**
     * 根据包名获取常量名字并装包
     *
     * @param packageName 需要装包的常量类包名
     * @param map         以<常量名，常量值>存储的HashMap
     * @return 返回装包后的数组适配器
     */
    private ArrayAdapter<String> generateAdapterFromClass(String packageName, HashMap<String, String> map) {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        try {
            Class<?> c = Class.forName(packageName);
            Field[] f = c.getDeclaredFields();
            for (Field field : f) {
                String name = field.getName();
                String value = String.valueOf(field.get(name));
                adapter.add(name);
                map.put(name, value);
            }
        } catch (ClassNotFoundException ignore) {
        } catch (IllegalAccessException e) {
            e.printStackTrace();
        }

        return adapter;
    }

    private final IRSReaderListener rs485listener = new IRSReaderListener() {
        @Override
        public void onRecvData(final byte[] data) {
            final String tempString = bin2hex(data);
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    String currentText = mRS485recv.getText().toString();
                    mRS485recv.setText(currentText + tempString + "\n");

                    String[] hexArray = tempString.split(" ");
                    if (Objects.equals(hexArray[0], "AA") && Objects.equals(hexArray[1], mAddress)) {
                        setSendMode();
                        byte[] result = processData(data);
                        mRS485Reader.rsSend(result);
                        String currentText1 = mRS485send.getText().toString();
                        mRS485send.setText(currentText1 + bin2hex(result) + "\n");
                        setReceiveMode();
                    }
                }
            });
        }
    };

    void setSendMode() {
        if (mRS485Reader.setMode(mRS485Type, CommonConstants.RSMode.SEND_MODE) == ResultCode.SUCCESS)
            mTvRS485drct.setText(getString(R.string.pos_sendmode));
    }

    void setReceiveMode() {
        if (mRS485Reader.setMode(mRS485Type, CommonConstants.RSMode.RECV_MODE) == ResultCode.SUCCESS)
            mTvRS485drct.setText(getString(R.string.pos_recvmode));
    }

    public static int calculateCRC16(byte[] data) {
        int crc = 0x0000;
        for (byte b : data) {
            crc ^= (b & 0xFF);
            for (int i = 0; i < 8; i++) {
                if ((crc & 0x0001) != 0) {
                    crc = (crc >>> 1) ^ 0xA001;  // рефлектированный полином
                } else {
                    crc = (crc >>> 1);
                }
            }
        }
        return crc & 0xFFFF;
    }

    public static byte[] processData(byte[] input) {
        // 1. Вычисляем CRC16
        int crc = calculateCRC16(removeFirstByte(input));

        // 2. Инверсия всех битов
        int inverted = crc ^ 0xFFFF;

        // 3. Переворачиваем порядок байт (little endian)
        byte low  = (byte) (inverted & 0xFF);
        byte high = (byte) ((inverted >> 8) & 0xFF);

        return new byte[]{ low, high };
    }

    public static byte[] removeFirstByte(byte[] input) {
        if (input == null || input.length <= 1) {
            return new byte[0]; // или null, в зависимости от задачи
        }
        return Arrays.copyOfRange(input, 1, 3);
    }
}