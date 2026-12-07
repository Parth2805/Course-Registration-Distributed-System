package HelloApll;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import org.omg.CORBA.ORB;
import org.omg.CosNaming.NameComponent;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.PortableServer.POA;
import org.omg.PortableServer.POAHelper;

class HelloImpl extends HelloPOA {

  private final Map<String, String> responseMessages = new HashMap<>();
  private int maxDelay = 5000;

  HelloImpl() {
    responseMessages.put("AC1", "Course Added Successfully");
    responseMessages.put("AC2", "Course Already Exists");
    responseMessages.put("AC3", "UnAuthorized Advisor");
    responseMessages.put("RC1", "Course Removed Successfully");
    responseMessages.put("RC2", "Course Does not Exist");
    responseMessages.put("RC3", "UnAuthorized Advisor");
    responseMessages.put("EC1", "Course Enrolled Successfully");
    responseMessages.put("EC2", "Course Not Available in this Semester");
    responseMessages.put(
        "EC3", "You are Already Enrolled in Max Number of Subjects for this Semester");
    responseMessages.put("EC4", "Course is Full");
    responseMessages.put("EC5", "You are already Enrolled in this Course");
    responseMessages.put(
        "EC7", "You are Already Enrolled in Max Number of Subjects from other Departments");
    responseMessages.put("DC1", "Course Dropped Successfully");
    responseMessages.put("DC2", "You are not Enrolled in this course for this Semester");
    responseMessages.put("SS1", "Swapping Successfully");
  }

  synchronized String callReplicas(String msg) {
    if (Boolean.getBoolean("course.localDemo")) {
      return callLocalReplica(msg);
    }

    int flag = 0;
    DatagramSocket ds1 = null;
    DatagramSocket ds2 = null;
    DatagramSocket ds3 = null;
    DatagramSocket ds = null;

    DatagramPacket dp1 = null;
    DatagramPacket dp2 = null;
    DatagramPacket dp3 = null;
    String rajan = "", parth = "", kishan = "";

     try {

      long v1, v2, v3;
      final long startTime = System.currentTimeMillis();
      ds1 = new DatagramSocket(7001); // parth
      ds2 = new DatagramSocket(7002); // rajan
      ds3 = new DatagramSocket(7003); // kishan
      ds3.setSoTimeout(maxDelay);

      ds = new DatagramSocket();
      byte rpurpose[] = msg.getBytes();
      InetAddress addr;

      String sequencerHost = Boolean.getBoolean("course.localDemo") ? "127.0.0.1" : "132.205.93.51";
      addr = InetAddress.getByName(sequencerHost);

      // sequencer send
      DatagramPacket dp = new DatagramPacket(rpurpose, rpurpose.length, addr, 7005);
      ds.send(dp);

      byte received1[] = new byte[1000];
      dp1 = new DatagramPacket(received1, received1.length);
      ds1.receive(dp1);
      final long stoptime1 = System.currentTimeMillis();
      v1 = stoptime1 - startTime;
      System.out.println(stoptime1 - startTime);
      //        System.out.println(new String(dp1.getData()));

      byte received2[] = new byte[1000];
      dp2 = new DatagramPacket(received2, received2.length);
      ds2.receive(dp2);
      final long stoptime2 = System.currentTimeMillis();
      v2 = stoptime2 - startTime;
      System.out.println(stoptime2 - startTime);
      //          System.out.println(new String(dp2.getData()));

      byte received3[] = new byte[1000];
      dp3 = new DatagramPacket(received3, received3.length);
      ds3.receive(dp3);
      final long stoptime3 = System.currentTimeMillis();
      v3 = stoptime3 - startTime;
      System.out.println(stoptime3 - startTime);
      //         System.out.println(new String(dp3.getData()));

      long min = v1;
      if (min < v2) {

        min = v2;
      } else if (min < v3) {

        min = v3;
      }

      maxDelay = (int) min + 10;

      System.out.println("Max Delay:" + maxDelay);

      System.out.println("++++++++++++++++++++");
      parth = new String(dp1.getData()).trim();
      System.out.println(parth);

      rajan = new String(dp2.getData()).trim();
      System.out.println(rajan);

      kishan = new String(dp3.getData()).trim();
      System.out.println(kishan);

      if (!rajan.equals(kishan) && kishan.equals(parth)) { // Majority

        DatagramPacket dpwarn =
            new DatagramPacket(
                "1".getBytes(), "1".length(), dp2.getAddress(), 3000); // sending msg to RM
        ds.send(dpwarn);
        if (responseMessages.containsKey(parth)) {
          return responseMessages.get(parth);

        } else {

          return parth;
        }
      }
    } catch (SocketTimeoutException e) {
      System.out.println("Timed Out");
      flag = 1;

    } catch (Exception e) {

      System.out.println(e.getMessage());
    } finally {

      if (flag == 1) {

         try {

          String replicaManagerHost =
              Boolean.getBoolean("course.localDemo") ? "127.0.0.1" : "132.205.93.50";
          InetAddress addr = InetAddress.getByName(replicaManagerHost);
          DatagramPacket dp = new DatagramPacket("Crash".getBytes(), "Crash".length(), addr, 2000);
          System.out.println(flag);
          ds.send(dp);

          parth = new String(dp1.getData()).trim();
          ds.close();
          ds1.close();
          ds2.close();
          ds3.close();
          flag = 0;
          return responseMessages.get(parth);

        } catch (IOException e) {
          e.printStackTrace();
        }
      }
      ds.close();
      ds1.close();
      ds2.close();
      ds3.close();
    }

    if (responseMessages.containsKey(parth)) {
      return responseMessages.get(parth);

    } else {

      return parth;
    }
  }

  private String callLocalReplica(String msg) {
    if (msg.length() < 4) {
       throw new IllegalArgumentException("Local demo request must include a department ID.");
    }

    int responsePort;
    switch (msg.substring(0, 4)) {
      case "COMP":
        responsePort = 7001;
        break;
      case "SOEN":
        responsePort = 7002;
        break;
      case "INSE":
        responsePort = 7003;
        break;
      default:
         throw new IllegalArgumentException("Unsupported department in local demo request: " + msg);
    }

     try (DatagramSocket responseSocket = new DatagramSocket(responsePort);
        DatagramSocket requestSocket = new DatagramSocket()) {
      responseSocket.setSoTimeout(maxDelay);
      InetAddress localHost = InetAddress.getByName("127.0.0.1");
      byte[] request = msg.getBytes();
      requestSocket.send(new DatagramPacket(request, request.length, localHost, 7005));

      byte[] response = new byte[1000];
      DatagramPacket responsePacket = new DatagramPacket(response, response.length);
      responseSocket.receive(responsePacket);
      String code =
          new String(
                  responsePacket.getData(), responsePacket.getOffset(), responsePacket.getLength())
              .trim();
      System.out.println("Local replica response: " + code);
      return responseMessages.containsKey(code) ? responseMessages.get(code) : code;
    } catch (IOException e) {
       throw new IllegalStateException("Local replica request failed for " + msg, e);
    }
  }

  @Override
  public String sayhello() {

    return "Hello";
  }

  @Override
  public synchronized String enrolcourse(String studentid, String courseid, String sem) {

    System.out.println("Inside enroll");
    String msg = studentid + ",Enrol" + "," + courseid + "," + sem;
    return callReplicas(msg);
  }

  @Override
  public String classSchedule(String studentid) {

    System.out.println("Inside classSchedule");
    String msg = studentid + ",Get";
    return callReplicas(msg);
  }

  @Override
  public String removeCourse(String studentid, String courseid, String sem) {

    System.out.println("Inside remove course");
    String msg = studentid + ",Drop" + "," + courseid + "," + sem;
    return callReplicas(msg);
  }

  @Override
  public String swapClasses(String studentid, String courseid, String sem, String newcourseid) {

    System.out.println("Inside Swap");
    String msg = studentid + ",Swap" + "," + courseid + "," + sem + "," + newcourseid;
    return callReplicas(msg);
  }

  @Override
  public String addCourse(String advisorid, String courseid, String sem, int capacity) {

    System.out.println("Inside AddCourse");
    String msg = advisorid + ",Add" + "," + courseid + "," + sem + "," + capacity;
    return callReplicas(msg);
  }

  @Override
  public synchronized String removeCourseA(String advisorid, String courseid, String sem) {

    System.out.println("Inside Remove Course");
    String msg = advisorid + ",Remove" + "," + courseid + "," + sem;
    return callReplicas(msg);
  }

  @Override
  public String listCourseAvailability(String advisorid, String sem) {

    System.out.println("Inside Remove Course");
    String msg = advisorid + ",List," + sem;
    return callReplicas(msg);
  }
}

public class FrontEnd {

  public static void main(String[] args) throws Exception {
    Properties orbProperties = new Properties();
    orbProperties.setProperty("org.omg.CORBA.ORBClass", "org.jacorb.orb.ORB");
    orbProperties.setProperty("org.omg.CORBA.ORBSingletonClass", "org.jacorb.orb.ORBSingleton");
    if (Boolean.getBoolean("course.localDemo")) {
      orbProperties.setProperty(
          "ORBInitRef.NameService", "corbaloc::127.0.0.1:1050/StandardNS/NameServer-POA/_root");
    }

    ORB orb = ORB.init(args, orbProperties);
    POA rootPoa = POAHelper.narrow(orb.resolve_initial_references("RootPOA"));
    rootPoa.the_POAManager().activate();

    HelloImpl helloImpl = new HelloImpl();
    org.omg.CORBA.Object reference = rootPoa.servant_to_reference(helloImpl);
    Hello helloReference = HelloHelper.narrow(reference);

    org.omg.CORBA.Object nameService = orb.resolve_initial_references("NameService");
    NamingContextExt namingContext = NamingContextExtHelper.narrow(nameService);
    NameComponent[] path = namingContext.to_name("Hello1");
    namingContext.rebind(path, helloReference);

    System.out.println("Front end ready and waiting ...");
    orb.run();
  }
}
