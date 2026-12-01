package org.watchsend.util;

import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * 跨网传输的加密层（1.20.0 重写）。
 *
 * 跨网走的是公共 ntfy 主题，topic 名虽然带 6 位传码，但本质仍是公开通道，
 * 原来直接把 zip 分片 base64 明文发出去，等于把文件内容挂在公网上。
 * 现在改成 AES-256-GCM：密钥由传码经 PBKDF2 派生，只有知道传码的另一端能解开，
 * 即使有人扫到同一个 topic，拿到的也只是密文。
 *
 * 密文格式：12 字节 IV + GCM 密文（含 16 字节 tag）。
 */
public class AesUtil {

    /** 固定盐：同一传码在任何设备上派生出同一把密钥，跨端才能互通。 */
    private static final byte[] SALT = "watchsend-crossnet-v2".getBytes();
    private static final int ITERATIONS = 1000;

    public static byte[] encrypt(byte[] plain, String pin) throws Exception {
        SecretKey key = derive(pin);
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(iv));
        byte[] ct = c.doFinal(plain);
        byte[] out = new byte[iv.length + ct.length];
        System.arraycopy(iv, 0, out, 0, iv.length);
        System.arraycopy(ct, 0, out, iv.length, ct.length);
        return out;
    }

    public static byte[] decrypt(byte[] data, String pin) throws Exception {
        if (data == null || data.length <= 12) throw new IllegalArgumentException("cipher too short");
        SecretKey key = derive(pin);
        byte[] iv = new byte[12];
        System.arraycopy(data, 0, iv, 0, 12);
        byte[] ct = new byte[data.length - 12];
        System.arraycopy(data, 12, ct, 0, ct.length);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(iv));
        return c.doFinal(ct);
    }

    private static SecretKey derive(String pin) throws Exception {
        SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
        return new SecretKeySpec(
                f.generateSecret(new PBEKeySpec(pin.toCharArray(), SALT, ITERATIONS, 256)).getEncoded(), "AES");
    }
}
