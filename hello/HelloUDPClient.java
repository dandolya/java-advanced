package info.kgeorgiy.ja.dolia.hello;

import info.kgeorgiy.java.advanced.hello.HelloClient;
import info.kgeorgiy.java.advanced.hello.NewHelloClient;

import java.util.List;

public class HelloUDPClient implements HelloClient, NewHelloClient {
    @Override
    public void newRun(List<Request> requests, int threads) {

    }

    @Override
    public void run(String host, int port, String prefix, int requests, int threads) {

    }
}
