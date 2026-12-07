package replicaManager;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;

public class ReplicaManager {
  private static final int SEQUENCER_PORT = 1600;
  private static final int REPLICA_PORT = 1700;
  private static final int FRONT_END_REPORT_PORT = 3000;
  private static final int REPLICA_MANAGER_REPORT_PORT = 2000;
  private static final int PACKET_BUFFER_SIZE = 1000;

  private int swapBugCount;

  private void multicast(String message, InetAddress address) throws IOException {
    byte[] payload = message.getBytes(StandardCharsets.UTF_8);
    DatagramPacket packet = new DatagramPacket(payload, payload.length, address, REPLICA_PORT);

     try (DatagramSocket socket = new DatagramSocket()) {
      socket.send(packet);
    }
  }

  private void listenForSequencedRequests() {
     try (DatagramSocket socket = new DatagramSocket(SEQUENCER_PORT)) {
      System.out.println("Replica manager listening for sequenced requests on " + SEQUENCER_PORT);

      while (true) {
        DatagramPacket packet = receive(socket);
        String message = decode(packet);

         try {
          routeRequest(message);
        } catch (IOException | RuntimeException e) {
          System.err.println("Unable to route sequenced request: " + e.getMessage());
        }
      }
    } catch (SocketException e) {
       throw new IllegalStateException("Unable to bind the sequencer listener", e);
    } catch (IOException e) {
       throw new IllegalStateException("Unable to receive a sequenced request", e);
    }
  }

  private void routeRequest(String message) throws IOException {
    String[] fields = message.split(",", 3);
    if (fields.length < 2 || fields[1].isEmpty()) {
       throw new IllegalArgumentException("Request is missing a department ID");
    }

    InetAddress replicaGroup;
    switch (fields[1].charAt(0)) {
      case 'C':
        replicaGroup = InetAddress.getByName("230.0.0.1");
        break;
      case 'S':
        replicaGroup = InetAddress.getByName("230.0.0.2");
        break;
      case 'I':
        replicaGroup = InetAddress.getByName("230.0.0.3");
        break;
      default:
         throw new IllegalArgumentException("Unknown department ID: " + fields[1]);
    }

    multicast(message, replicaGroup);
  }

  private void listenForFrontEndReports() {
     try (DatagramSocket socket = new DatagramSocket(FRONT_END_REPORT_PORT)) {
      System.out.println(
          "Replica manager listening for front-end reports on " + FRONT_END_REPORT_PORT);

      while (true) {
        receive(socket);
        swapBugCount++;
        if (swapBugCount == 3) {
          sendReplicaManagerReport(socket);
        }
      }
    } catch (SocketException e) {
       throw new IllegalStateException("Unable to bind the front-end report listener", e);
    } catch (IOException e) {
       throw new IllegalStateException("Unable to receive a front-end report", e);
    }
  }

  private void sendReplicaManagerReport(DatagramSocket socket) throws IOException {
    byte[] payload = "Bug".getBytes(StandardCharsets.UTF_8);
    DatagramPacket packet =
        new DatagramPacket(
            payload,
            payload.length,
            InetAddress.getByName("localhost"),
            REPLICA_MANAGER_REPORT_PORT);
    socket.send(packet);
  }

  private static DatagramPacket receive(DatagramSocket socket) throws IOException {
    byte[] buffer = new byte[PACKET_BUFFER_SIZE];
    DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
    socket.receive(packet);
    return packet;
  }

  private static String decode(DatagramPacket packet) {
    return new String(
        packet.getData(), packet.getOffset(), packet.getLength(), StandardCharsets.UTF_8);
  }

  public static void main(String[] args) {
    ReplicaManager manager = new ReplicaManager();

    Thread sequencerListener =
        new Thread(manager::listenForSequencedRequests, "sequencer-listener");
    Thread frontEndReportListener =
        new Thread(manager::listenForFrontEndReports, "front-end-report-listener");

    sequencerListener.start();
    frontEndReportListener.start();
  }
}
