package info.kgeorgiy.ja.dolia.walk;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class Walk {
    private final static String ALGORITHM = "SHA-256";
    private final static Charset ENCODING = StandardCharsets.UTF_8;
    private final static String DEFAULT_HASH = "0000000000000000";

    private static String convert(byte[] array) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(Integer.toHexString((array[i] & 0xff) / 16));
            sb.append(Integer.toHexString((array[i] & 0xff) % 16));
        }
        return sb.toString();
    }

    private static String findHash(String fileName, MessageDigest messageDigest) {
        try {
            Path filePath = Path.of(fileName);
            try (InputStream inputStream = Files.newInputStream(filePath)) {
                byte[] buffer = new byte[1024];
                int len = 1;
                while (len > 0) {
                    len = inputStream.read(buffer);
                    if (len != -1) {
                        messageDigest.update(buffer, 0, len);
                    }
                }
                byte[] hashByte = messageDigest.digest();
                messageDigest.reset();
                return convert(hashByte);
            }
        } catch (InvalidPathException | IOException e) {
            return DEFAULT_HASH;
        }
    }

    private static void walk(BufferedReader in, BufferedWriter out, MessageDigest messageDigest) {
        try {
            String fileName = in.readLine();
            while (fileName != null) {
                String hash = findHash(fileName, messageDigest);
                try {
                    out.write(hash + " " + fileName + System.lineSeparator());
                } catch (IOException e) {
                    System.err.println("can't write in output file\n" + e.getMessage());
                    break;
                }
                fileName = in.readLine();
            }
        } catch (IOException e) {
            System.err.println("can't read from input file\n" + e.getMessage());
        }
    }

    public static void main(String[] args) {
        if (args == null || args.length != 2 || args[0] == null || args[1] == null) {
            System.err.println("invalid arguments");
            return;
        }
        try {
            Path inPath = Path.of(args[0]);
            try (BufferedReader in = Files.newBufferedReader(inPath, ENCODING)) {
                Path outPath = Path.of(args[1]);
                MessageDigest messageDigest = MessageDigest.getInstance(ALGORITHM);
                Path parent = outPath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                try (BufferedWriter out = Files.newBufferedWriter(outPath, ENCODING)) {
                    walk(in, out, messageDigest);
                } catch (IOException e) {
                    System.err.println("can't open or create output file\n" + e.getMessage());
                }
            } catch (IOException e) {
                System.err.println("can't open input file\n" + e.getMessage());
            } catch (NoSuchAlgorithmException e) {
                System.err.println("can't find hash by java standard library");
            } catch (InvalidPathException e) {
                System.err.println("can't create Path for output file\n" + e.getMessage());
            }
        } catch (InvalidPathException e) {
            System.err.println("can't create Path for input file\n" + e.getMessage());
        }
    }
}