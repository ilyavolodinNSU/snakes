package ru.snake.controller.server;

import me.ippolitov.fit.snakes.SnakesProto;
import ru.snake.model.generator.IdGenerator;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

public class Client {
    private InetAddress address;
    private int port;
    private long id;
    private List<Long> msgSeqs = new ArrayList<Long>();

    private int leftTime;
    private int timeout;

    private SnakesProto.NodeRole role;


    public Client(InetAddress address, int port, int timeout, SnakesProto.NodeRole role) {
        this.address = address;
        this.port = port;
        id = IdGenerator.newId();
        this.timeout = timeout;
        this.leftTime = timeout;
        this.role = role;
    }

    public Client (InetAddress address, int port, int timeout, SnakesProto.NodeRole role, int id) {
        this.address = address;
        this.port = port;
        this.id = id;
        this.timeout = timeout;
        this.leftTime = timeout;
        this.role = role;
    }

    public void setRole(SnakesProto.NodeRole role) {
        this.role = role;
    }

    public SnakesProto.NodeRole getRole() {
        return role;
    }


    public void resetTimer() {
        leftTime = timeout;
    }

    public int getLeftTime() {
        return leftTime;
    }

    public void setLeftTime(int leftTime) {
        this.leftTime = leftTime;
    }

    public long getId() {
        return id;
    }

    public void addMsgSeq(long seq) {
        msgSeqs.add(seq);
    }

    public boolean findMsgSeq(long seq) {
        for (Long i : msgSeqs) {
            if (i == seq) {
                return true;
            }
        }
        return false;
    }

    public InetAddress getAddress() {
        return address;
    }

    public int getPort() {
        return port;
    }

    public void setPort(int port) {
        this.port = port;
    }

    public void setAddress(InetAddress loopbackAddress) {
        this.address = loopbackAddress;
    }
}
