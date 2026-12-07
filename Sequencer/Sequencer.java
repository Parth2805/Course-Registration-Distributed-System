package Sequencer;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class Sequencer {
  private static final int FRONT_END_PORT = 7005;
  private static final int REPLICA_MANAGER_PORT = 1600;

  private int nextSequenceId;

  private void forwardRequest(String request) {
    String sequencedRequest = nextSequenceId + "," + request;
    byte[] payload = sequencedRequest.getBytes(StandardCharsets.UTF_8);

     try (DatagramSocket socket = new DatagramSocket()) {
      DatagramPacket packet =
          new DatagramPacket(
              payload, payload.length, InetAddress.getByName("localhost"), REPLICA_MANAGER_PORT);
      socket.send(packet);
      System.out.println("Sequenced request " + nextSequenceId + ": " + request);
      nextSequenceId++;
    } catch (IOException e) {
      System.err.println("Unable to forward sequenced request: " + e.getMessage());
    }
  }

  private void listenForRequests() {
     try (DatagramSocket socket = new DatagramSocket(FRONT_END_PORT)) {
      System.out.println("Sequencer listening on UDP port " + FRONT_END_PORT);

      while (true) {
        byte[] buffer = new byte[1000];
        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
        socket.receive(packet);

        String request =
            new String(
                packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
        forwardRequest(request);
      }
    } catch (SocketException e) {
       throw new IllegalStateException("Unable to bind the sequencer port", e);
    } catch (IOException e) {
       throw new IllegalStateException("Unable to receive a front-end request", e);
    }
  }

  public static void main(String[] args) {
    new Sequencer().listenForRequests();
  }
}
