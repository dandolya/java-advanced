package info.kgeorgiy.ja.dolia.implementor;

import info.kgeorgiy.java.advanced.implementor.Impler;
import info.kgeorgiy.java.advanced.implementor.ImplerException;
import info.kgeorgiy.java.advanced.implementor.tools.JarImpler;

import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Parameter;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Can be used for creating .java or .jar file that implements by interface
 */
public class Implementor implements Impler, JarImpler {

    /**
     * Do nothing. Just return new Implementor
     */
    public Implementor() {}

    /**
     * Constant value, equals tab in code redactor
     */
    private static final String SPACES = "    ";
    /**
     * Constant value of System.lineSeparator()
     */
    private static final String SEPARATOR = System.lineSeparator();

    /**
     * Creates {@link String} value of {@link Method}.
     * Returned "method" contains same parameters with same names and return default value of any type.
     * Can't create method with generics
     *
     * @param method given {@link Method}
     * @return {@link String} value of {@code method} that return default value of returned type
     */
    private String createMethod(Method method) {
        StringBuilder sb = new StringBuilder();
        Class<?> returnType = method.getReturnType();
        sb.append(SPACES + "public ").append(returnType.getCanonicalName()).append(" ").append(method.getName()).append("(");
        Parameter[] parameters = method.getParameters();
        for (int i = 0; i < parameters.length; i++) {
            sb.append(parameters[i].getType().getCanonicalName()).append(" ").append(parameters[i].getName());
            if (i + 1 < parameters.length) {
                sb.append(", ");
            }
        }
        sb.append(") {").append(SEPARATOR).append(SPACES).append(SPACES).append("return");
        if (returnType != void.class) {
            if (returnType.isPrimitive()) {
                if (returnType == boolean.class) {
                    sb.append(" false");
                } else {
                    sb.append(" 0");
                }
            } else {
                sb.append(" null");
            }
        }
        sb.append(";").append(SEPARATOR).append(SPACES).append("}").append(SEPARATOR);
        return sb.toString();
    }

    /**
     * Creating {@link String} value of {@link Class} with all must for compilation methods by interface.
     * Can create class ONLY by interface.
     *
     * @param token class by that returned class will be implements
     * @return full class that implements {@code token}
     */
    private String createClassByInterface(Class<?> token) {
        StringBuilder sb = new StringBuilder();
        if (!token.getPackageName().isEmpty()) {
            sb.append("package ").append(token.getPackageName()).append(";").append(SEPARATOR).append(SEPARATOR);
        }

        sb.append("public class ").append(token.getSimpleName()).append("Impl implements ").append(token.getCanonicalName())
                .append(" {").append(SEPARATOR);
        for (Method method : token.getMethods()) {
            if (!method.isDefault() && Modifier.isPublic(method.getModifiers()) && !Modifier.isStatic(method.getModifiers())) {
                sb.append(SEPARATOR).append(createMethod(method));
            }
        }
        sb.append("}");
        return sb.toString();
    }

    /**
     * returns new path with token with new extension and in the new path, but in the same package as token and with suffix "Impl"
     *
     * @param path any {@link Path} in that will be new file
     * @param token any {@link Class}, needs to take this PackageName
     * @param extension new extension of file
     * @return new path of "{@code path}" and "{@code  token} with new {@code extension}"
     */
    Path createPath(Path path, Class<?> token, String extension) {
        return Path.of(
                path.toString(),
                token.getPackageName().replace('.', File.separatorChar),
                token.getSimpleName() + "Impl." + extension);
    }

    /**
     * Creating new class implements {@code token}. New class will be in the same directory and same package.
     * The name of new class will be {@code token} class name with suffix "Impl".
     * {@code token} can be interface only. All methods of new class will return default type value.
     *
     * @param token the class by that new class must be implements
     * @param root the root, where is now {@code token} and there new class will be
     * @throws ImplerException if not possible to create or write new class
     */
    @Override
    public void implement(Class<?> token, Path root) throws ImplerException {
        if (Modifier.isPrivate(token.getModifiers())) {
            throw new ImplerException("can't implements by private class");
        }
        if (!token.isInterface()) {
            throw new ImplerException("first argument can be interface only");
        }
        try {
            Path path = createPath(root, token, "java");
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write(createClassByInterface(token));
            } catch (IOException e) {
                throw new ImplerException("can't create or write to file", e);
            }
        } catch (InvalidPathException | IOException e) {
            throw new ImplerException("can't create path to file", e);
        }
    }

    /**
     * return full path of any class
     *
     * @param aClass class, that full path we want
     * @return full path to the class
     *
     * @throws ImplerException throws if method can't create path
     */
    private static Path getClassPath(Class<?> aClass) throws ImplerException {
        try {
            return Path.of(aClass.getProtectionDomain().getCodeSource().getLocation().toURI());
        } catch (final URISyntaxException e) {
            throw new ImplerException("can't create path ", e);
        }
    }

    /**
     * Compiles java file, that implemented by interface.
     *
     * @param name full name of compiling java file
     * @param aInterface interface by that {@code name} class implements
     * @throws ImplerException throws if method can't find java compiler with {@link ToolProvider} or can't compile java file
     */
    private static void compile(String name, Class<?> aInterface) throws ImplerException {
        final JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new ImplerException("Could not find java compiler, include tools.jar to classpath");
        }
        final String[] args = {name, "-cp", getClassPath(aInterface).toString(), "-encoding", "UTF-8"};
        try {
            final int exitCode = compiler.run(null, null, null, args);
            if (exitCode != 0) {
                throw new ImplerException("compile error, code: " + exitCode);
            }
        } catch (NullPointerException e) {
            throw new ImplerException("null", e);
        }
    }

    /**
     * Creating new .jar file that contains compiled java file implements by transferred interface.
     *
     * @param aClass class for implementing
     * @param path name of new .jar file that will contain compailed java file
     * @throws ImplerException throws if method can't implement, compile {@code aClass} or write new .jar file
     */
    @Override
    public void implementJar(Class<?> aClass, Path path) throws ImplerException {
        if (path == null) {
            throw new ImplerException("path can't be null");
        }
        Path dir;
        if (path.getParent() == null) {
            dir = Path.of("dir", "for", "compiling", "dolia", "daniil");
        } else {
            dir = Path.of(path.getParent().toString(), "dir");
        }
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new ImplerException("can't create dir", e);
        }
        implement(aClass, dir);
        compile(createPath(dir, aClass, "java").toString(), aClass);
        
        try (ZipOutputStream outputStream = new ZipOutputStream(Files.newOutputStream(path))) {
            outputStream.putNextEntry(new ZipEntry(createPath(Path.of(""), aClass, "class").toString().replace(File.separatorChar, '/')));
            Files.copy(createPath(dir, aClass, "class"), outputStream);
        } catch (IOException e) {
            throw new ImplerException("can't create jar file", e);
        }
        try {
            Files.deleteIfExists(createPath(dir, aClass, "java"));
            Files.deleteIfExists(createPath(dir, aClass, "class"));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    /**
     * Creating implemented .java or .jar files.
     * If {@code args} contains 1 {@link String} tries to create java file implements by this one.
     * If {@code args} contains 3 {@link String} and first one is "-jar" option, than trying to create .jar file by second argument
     * with third argument as name.
     *
     * @param args massive with parameters
     */
    public static void main(String[] args) {
        try {
            if (args.length == 1) {
                new Implementor().implement(Class.forName(args[0]), Path.of(""));
            } else if (args.length == 3 && args[0].equals("-jar")) {
                new Implementor().implementJar(Class.forName(args[0]), Path.of(args[2]));
            } else {
                System.err.println("wrong arguments");
            }
        } catch (ImplerException e) {
            System.err.println("can't create java class\n" + e.getMessage());
        } catch (ClassNotFoundException e) {
            System.err.println("no such class: " + args[0]);
        } catch (InvalidPathException e) {
            System.err.println("no such path: " + args[2]);
        }
    }
}

// note -- jar_script.bat не работает

//error: file not found: java-advanced-2025\modules\info.kgeorgiy.java.advanced.implementor\info\kgeorgiy\java\advanced\implementor\ImplerException.java
//Usage: javac <options> <source files>
//use --help for a list of possible options
//error: file not found: java-advanced-2025\modules\info.kgeorgiy.java.advanced.implementor\info\kgeorgiy\java\advanced\implementor\Impler.java
//Usage: javac <options> <source files>
//use --help for a list of possible options
//error: file not found: java-advanced-2025\modules\info.kgeorgiy.java.advanced.implementor.tools\info\kgeorgiy\java\advanced\implementor\tools\JarImpler.java
//Usage: javac <options> <source files>
//use --help for a list of possible options
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:3: error: package info.kgeorgiy.java.advanced.implementor does not exist
//import info.kgeorgiy.java.advanced.implementor.Impler;
//                                              ^
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:4: error: package info.kgeorgiy.java.advanced.implementor does not exist
//import info.kgeorgiy.java.advanced.implementor.ImplerException;
//                                              ^
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:5: error: package info.kgeorgiy.java.advanced.implementor.tools does not exist
//import info.kgeorgiy.java.advanced.implementor.tools.JarImpler;
//                                                    ^
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:26: error: cannot find symbol
//public class Implementor implements Impler, JarImpler {
//                                    ^
//  symbol: class Impler
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:26: error: cannot find symbol
//public class Implementor implements Impler, JarImpler {
//                                            ^
//  symbol: class JarImpler
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:126: error: cannot find symbol
//    public void implement(Class<?> token, Path root) throws ImplerException {
//                                                            ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:157: error: cannot find symbol
//    private static Path getClassPath(Class<?> aClass) throws ImplerException {
//                                                             ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:172: error: cannot find symbol
//    private static void compile(String name, Class<?> aInterface) throws ImplerException {
//                                                                         ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:196: error: cannot find symbol
//    public void implementJar(Class<?> aClass, Path path) throws ImplerException {
//                                                                ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:125: error: method does not override or implement a method from a supertype
//    @Override
//    ^
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:128: error: cannot find symbol
//            throw new ImplerException("can't implements by private class");
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:131: error: cannot find symbol
//            throw new ImplerException("first argument can be interface only");
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:142: error: cannot find symbol
//                throw new ImplerException("can't create or write to file", e);
//                          ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:145: error: cannot find symbol
//            throw new ImplerException("can't create path to file", e);
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:161: error: cannot find symbol
//            throw new ImplerException("can't create path ", e);
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:175: error: cannot find symbol
//            throw new ImplerException("Could not find java compiler, include tools.jar to classpath");
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:181: error: cannot find symbol
//                throw new ImplerException("compile error, code: " + exitCode);
//                          ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:184: error: cannot find symbol
//            throw new ImplerException("null", e);
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:195: error: method does not override or implement a method from a supertype
//    @Override
//    ^
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:198: error: cannot find symbol
//            throw new ImplerException("path can't be null");
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:209: error: cannot find symbol
//            throw new ImplerException("can't create dir", e);
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:218: error: cannot find symbol
//            throw new ImplerException("can't create jar file", e);
//                      ^
//  symbol:   class ImplerException
//  location: class Implementor
//..\java-solutions\info\kgeorgiy\ja\dolia\implementor\Implementor.java:245: error: cannot find symbol
//        } catch (ImplerException e) {
//                 ^
//  symbol:   class ImplerException
//  location: class Implementor
//23 errors
//info : no such file or directory


//note -- javadoc_script.bat также не работает

//error: File not found: "java-advanced-2025\modules\info.kgeorgiy.java.advanced.implementor\info\kgeorgiy\java\advanced\implementor\ImplerException.java"
//1 error

//note -- jar-файл должен быть запускаемым (в MANIFEST.MF должны быть атрибуты Main-Class и Class-Path)