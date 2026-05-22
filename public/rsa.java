import java.math.BigInteger;
import java.security.SecureRandom;

public class rsa {
    public static void main(String[] args) {
        int bitLength = 1024;
        SecureRandom rnd = new SecureRandom();

        // 1. 生成大素数 p 和 q
        BigInteger p = BigInteger.probablePrime(bitLength / 2, rnd);
        BigInteger q = BigInteger.probablePrime(bitLength / 2, rnd);

        // 2. 计算 n 和 L
        BigInteger n = p.multiply(q);
        BigInteger L = p.subtract(BigInteger.ONE).multiply(q.subtract(BigInteger.ONE));

        // 3. 选择公钥 e (通常为 65537)
        BigInteger e = BigInteger.valueOf(65537);

        // 4. 计算私钥 d
        BigInteger d = e.modInverse(L);

        // 测试加密解密
        String message = "ABC";
        BigInteger m = new BigInteger(message.getBytes());
        String mString = m.toString();

        // 加密: c = m^e mod n
        BigInteger c = m.modPow(e, n);
        // 解密: decoded_m = c^d mod n
        BigInteger decodedM = c.modPow(d, n);

        System.out.println("原始数据: " + message);
        System.out.println("加密签名："+mString);
        System.out.println("解密结果: " + new String(decodedM.toByteArray()));
    }
}