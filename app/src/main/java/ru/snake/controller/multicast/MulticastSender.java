package ru.snake.controller.multicast;

import me.ippolitov.fit.snakes.SnakesProto.*;
import ru.snake.controller.MainController;
import ru.snake.controller.parsers.ProtocolParser;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class MulticastSender implements Runnable {
    DatagramSocket socket;
    GameMessage message;

    String multicastAddress;
    int multicastPort;
    int width;
    int height;
    int foodStatic;
    long stateDelay;
    String gameName;
    public MulticastSender(int width, int height, int foodStatic, long stateDelay, String gameName, DatagramSocket socket, String multicastAddress, int multicastPort) {
        try {
            this.socket = socket;
            this.multicastAddress = multicastAddress;
            this.multicastPort = multicastPort;
            this.width = width;
            this.height = height;
            this.foodStatic = foodStatic;
            this.stateDelay = stateDelay;
            this.gameName = gameName;
        }
        catch (Exception e) {
            e.printStackTrace();
        }
    }


    public void send(int width, int height, int foodStatic, long stateDelay, String gameName)  {
        try {

            InetAddress group = InetAddress.getByName(multicastAddress);

            while (true) {
                this.message = ProtocolParser.buildAnnouncementMessage(width, height, foodStatic, stateDelay, gameName, MainController.getInstance().getClientList());
                byte[] buf = message.toByteArray();
                DatagramPacket packet = new DatagramPacket(buf, buf.length, group, multicastPort);
                socket.send(packet);
                System.out.println("multicast socket port: " + socket.getLocalPort());
                Thread.sleep(1000);
            }

        } catch (InterruptedException e) {
            System.out.println("MulticastSender interrupted");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void run() {
        send(width, height, foodStatic, stateDelay, gameName);
    }

    public void takeOverControl(DatagramSocket socket) {
        System.out.println("Taking over control: " + socket.getLocalPort());
        this.socket = socket;
    }
}
