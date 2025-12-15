package ru.snake.controller.multicast;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.controller.MainController;

import java.io.IOException;
import java.net.*;
import java.util.Arrays;

public class MulticastReceiver implements Runnable {
    String multicastAddress;
    int port;
    MulticastSocket socket;
    public MulticastReceiver(String multicastAddress, int port, MulticastSocket socket) {
        this.multicastAddress = multicastAddress;
        this.port = port;
        this.socket = socket;
    }

    public void listen() {
        try {

            //айпишник в объекте
            InetAddress ia = InetAddress.getByName(multicastAddress);
            InetSocketAddress isa = new InetSocketAddress(ia, 0);

            socket.setOption(StandardSocketOptions.IP_MULTICAST_LOOP, true);


            //NetworkInterface nif = NetworkInterface.getByName("wireless_32768");
            socket.joinGroup(isa, null);

            byte[] buf = new byte[10024];
            while (true) {
                DatagramPacket packet = new DatagramPacket(buf, buf.length);
                socket.receive(packet);
                InetAddress senderIp = packet.getAddress();
                int senderPort = packet.getPort();

                // Копируем только реально полученные данные
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(packet.getData(), 0, data, 0, packet.getLength());

                System.out.println(Arrays.toString(packet.getData()));
                SnakesProto.GameMessage message = SnakesProto.GameMessage.parseFrom(data);

                if (!message.getAnnouncement().getGamesList().isEmpty()) {
                    var game = message.getAnnouncement().getGames(0);
                    MainController.getInstance().addJoinableGame(
                            game.getGameName(),
                            game.getPlayers().getPlayersCount(),
                            senderIp,
                            senderPort,
                            game.getConfig().getWidth(),
                            game.getConfig().getHeight(),
                            game.getConfig().getStateDelayMs(),
                            game.getConfig().getFoodStatic()
                    );

                }
            }

        } catch (IOException e) {
            System.out.println(e);
            System.out.println("Multicast received: stopped");
        }

    }

    @Override
    public void run() {
        listen();
    }

}
