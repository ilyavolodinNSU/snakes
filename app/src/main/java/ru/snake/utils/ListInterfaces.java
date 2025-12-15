package ru.snake.utils;

import java.net.*;

public class ListInterfaces {
    public static void main(String[] args) throws Exception {
        for (NetworkInterface nif : java.util.Collections.list(NetworkInterface.getNetworkInterfaces())) {
            System.out.println(nif.getName() + " : " + nif.getDisplayName());
        }
    }
}
