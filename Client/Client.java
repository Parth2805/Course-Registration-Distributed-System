package HelloApll;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Scanner;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.omg.CORBA.ORB;
import org.omg.CORBA.ORBPackage.InvalidName;
import org.omg.CosNaming.NamingContextExt;
import org.omg.CosNaming.NamingContextExtHelper;
import org.omg.CosNaming.NamingContextPackage.CannotProceed;
import org.omg.CosNaming.NamingContextPackage.NotFound;

public class Client {
  private static final String SMOKE_TEST_ARGUMENT = "--smoke-test";

  public static void main(String[] args)
       throws NotFound,
          CannotProceed,
          org.omg.CosNaming.NamingContextPackage.InvalidName,
          InterruptedException,
          ExecutionException {
    Hello service = connectToFrontEnd(args);

    if (Arrays.asList(args).contains(SMOKE_TEST_ARGUMENT)) {
      runSmokeTest(service);
      return;
    }

    runInteractiveClient(service);
  }

  private static Hello connectToFrontEnd(String[] args)
       throws NotFound, CannotProceed, org.omg.CosNaming.NamingContextPackage.InvalidName {
    Properties orbProperties = new Properties();
    orbProperties.setProperty("org.omg.CORBA.ORBClass", "org.jacorb.orb.ORB");
    orbProperties.setProperty("org.omg.CORBA.ORBSingletonClass", "org.jacorb.orb.ORBSingleton");

    if (Boolean.getBoolean("course.localDemo")) {
      orbProperties.setProperty(
          "ORBInitRef.NameService", "corbaloc::127.0.0.1:1050/StandardNS/NameServer-POA/_root");
    }

    String[] orbArgs =
        Arrays.stream(args)
            .filter(argument -> !SMOKE_TEST_ARGUMENT.equals(argument))
            .toArray(String[]::new);
    ORB orb = ORB.init(orbArgs, orbProperties);

     try {
      org.omg.CORBA.Object nameService = orb.resolve_initial_references("NameService");
      NamingContextExt namingContext = NamingContextExtHelper.narrow(nameService);
      return HelloHelper.narrow(namingContext.resolve_str("Hello1"));
    } catch (InvalidName e) {
       throw new IllegalStateException("Unable to resolve the CORBA NameService", e);
    }
  }

  private static void runInteractiveClient(Hello service) {
    Scanner input = new Scanner(System.in);

    while (true) {
      System.out.println("Enter ID:");
      String userId = input.nextLine();
      if (userId.length() < 5) {
        System.out.println("ID must contain at least 5 characters.");
        continue;
      }

      if (userId.charAt(4) == 'S') {
        runStudentMenu(service, input, userId);
      } else {
        runAdvisorMenu(service, input, userId);
      }

      System.out.println("Press 1 to LOG IN/2 to Close the Application:");
      int status = input.nextInt();
      input.nextLine();
      if (status == 2) {
        break;
      }
    }

    System.out.println(service.sayhello());
  }

  private static void runStudentMenu(Hello service, Scanner input, String studentId) {
    while (true) {
      System.out.println("1.Enroll for a course");
      System.out.println("2.Drop a course");
      System.out.println("3.Swap Course");
      System.out.println("4.Class Schedule");
      System.out.println("5.Logout");
      System.out.println("Enter Choice");

      int choice = input.nextInt();
      input.nextLine();
      String courseId;
      String semester;

      switch (choice) {
        case 1:
          System.out.print("Enter CourseID:");
          courseId = input.nextLine();
          System.out.print("Enter Semester:");
          semester = input.nextLine();
          System.out.println(service.enrolcourse(studentId, courseId, semester));
          break;
        case 2:
          System.out.println("Enter CourseID to drop:");
          courseId = input.nextLine();
          System.out.println("Enter Semester to drop:");
          semester = input.nextLine();
          System.out.println(service.removeCourse(studentId, courseId, semester));
          break;
        case 3:
          System.out.println("Enter CourseID to remove:");
          courseId = input.nextLine();
          System.out.println("Enter CourseID to add:");
          String newCourseId = input.nextLine();
          System.out.println("Enter semester:");
          semester = input.nextLine();
          System.out.println(service.swapClasses(studentId, courseId, semester, newCourseId));
          break;
        case 4:
          System.out.println(service.classSchedule(studentId));
          break;
        case 5:
          return;
        default:
          System.out.println("Invalid choice.");
      }
    }
  }

  private static void runAdvisorMenu(Hello service, Scanner input, String advisorId) {
    while (true) {
      System.out.println("1.Add course");
      System.out.println("2.Remove a course");
      System.out.println("3.Course List");
      System.out.println("4.Logout");
      System.out.println("Enter Choice");

      int choice = input.nextInt();
      input.nextLine();
      String courseId;
      String semester;

      switch (choice) {
        case 1:
          System.out.println("Adding course for student (y/n)?");
          boolean addForStudent = "y".equals(input.nextLine());
          System.out.println("Enter CourseID:");
          courseId = input.nextLine();
          System.out.println("Enter Semester:");
          semester = input.nextLine();

          if (addForStudent) {
            System.out.println("Enter Student ID:");
            String studentId = input.nextLine();
            System.out.println(service.enrolcourse(studentId, courseId, semester));
          } else {
            System.out.println("Enter Capacity:");
            int capacity = input.nextInt();
            input.nextLine();
            System.out.println(service.addCourse(advisorId, courseId, semester, capacity));
          }
          break;
        case 2:
          System.out.println("Removing course for student (y/n)?");
          boolean removeForStudent = "y".equals(input.nextLine());
          System.out.println("Enter CourseID to remove:");
          courseId = input.nextLine();
          System.out.println("Enter semester:");
          semester = input.nextLine();

          if (removeForStudent) {
            System.out.println("Enter Student ID:");
            String studentId = input.nextLine();
            System.out.println(service.removeCourse(studentId, courseId, semester));
          } else {
            System.out.println(service.removeCourseA(advisorId, courseId, semester));
          }
          break;
        case 3:
          System.out.println("Enter Semester:");
          semester = input.nextLine();
          System.out.println(service.listCourseAvailability(advisorId, semester));
          break;
        case 4:
          return;
        default:
          System.out.println("Invalid choice.");
      }
    }
  }

  private static void runSmokeTest(Hello service) throws InterruptedException, ExecutionException {
    System.out.println(
        "Running concurrent CORBA requests. Use test data; these calls can modify enrollments.");
    List<Callable<String>> requests =
        Arrays.asList(
            () -> service.enrolcourse("COMPS6001", "COMP7003", "Fall"),
            () -> service.enrolcourse("SOENS6001", "COMP7001", "Fall"),
            () -> service.enrolcourse("INSES6001", "COMP7001", "Fall"),
            () -> service.removeCourseA("COMPA1111", "COMP7001", "Fall"));
    ExecutorService executor = Executors.newFixedThreadPool(requests.size());

     try {
      List<Future<String>> results = executor.invokeAll(requests);
      for (int i = 0; i < results.size(); i++) {
        System.out.println("Smoke test " + (i + 1) + " response: " + results.get(i).get());
      }
    } finally {
      executor.shutdownNow();
    }
  }
}
