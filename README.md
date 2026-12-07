# Course Registration Distributed System

A Java course-registration application demonstrating a distributed service architecture. Students can enroll in, drop, swap, and view courses; advisors can add or remove courses and list availability.

## Architecture

```text
Console client
    │ CORBA
    ▼
Front end ── UDP ──> Sequencer ──> Replica manager
                                         │ Multicast
                 ┌───────────────────────┼───────────────────────┐
                 ▼                       ▼                       ▼
           COMP replica             SOEN replica             INSE replica
                 └───────────────────────┴───────────────────────┘
                                  UDP responses
```

The front end exposes a CORBA service and sends each request to the sequencer. The sequencer assigns a sequence ID, and the replica manager forwards the request by multicast to the matching department replica. The current Maven build uses the Replica 3 implementation. Replica 1 and Replica 2 contain separate implementations and are not included in that build.

## Technology

- Java (compiled with Java 8 source compatibility)
- Maven
- JacORB for CORBA
- UDP sockets and multicast for service-to-service messaging

## Build

Install a JDK and Maven, then run these commands from the repository root in PowerShell:

```powershell
mvn -f Client\pom.xml clean compile
```

Maven resolves the JacORB dependencies declared in [`Client/pom.xml`](Client/pom.xml).

## Run the localhost demo

The local demo requires the NameService, sequencer, replica manager, all three Replica 3 servers, and the front end. From the repository root, generate the dependency classpath once:

```powershell
mvn -f Client\pom.xml dependency:build-classpath "-Dmdep.outputFile=$((Get-Location).Path)\Client\target\classpath.txt"
```

Start each service in its own PowerShell terminal, in the order below. In every terminal, define the Java executable and classpath:

```powershell
$java = Join-Path $env:JAVA_HOME 'bin\java.exe'
$classPath = 'Client\target\classes;' + (Get-Content 'Client\target\classpath.txt' -Raw).Trim()
```

If `JAVA_HOME` is not set, set it to your JDK installation directory before defining `$java`.

1. Start JacORB's NameService:

   ```powershell
   & $java -DOAPort=1050 -cp $classPath org.jacorb.naming.NameServer
   ```

2. Start the sequencer:

   ```powershell
   & $java -cp $classPath Sequencer.Sequencer
   ```

3. Start the replica manager:

   ```powershell
   & $java -cp $classPath replicaManager.ReplicaManager
   ```

4. Start one server for each department:

   ```powershell
   & $java -cp $classPath Server.Comp
   ```

   ```powershell
   & $java -cp $classPath Server.Soen
   ```

   ```powershell
   & $java -cp $classPath Server.Inse
   ```

5. Start the front end in local-demo mode:

   ```powershell
   & $java -Dcourse.localDemo=true -cp $classPath HelloApll.FrontEnd
   ```

6. In another terminal, run the concurrent smoke test:

   ```powershell
   & $java -Dcourse.localDemo=true -cp $classPath HelloApll.Client --smoke-test
   ```

   To use the interactive student/advisor menus instead, omit `--smoke-test`.

The smoke test submits enrollment and removal requests and can change the replicas' in-memory data. Restart the three replica processes to reset that state. Stop the services with **Ctrl+C** in their respective terminals.

## Source layout

| Path | Contents |
| --- | --- |
| [`Client/`](Client) | Console client and Maven build |
| [`Front End/`](Front%20End) | CORBA front end and generated CORBA bindings |
| [`Sequencer/`](Sequencer) | UDP request sequencing |
| [`replicaManager/`](replicaManager) | Request routing and replica multicast |
| [`Replica 1/`](Replica%201), [`Replica 2/`](Replica%202) | Separate replica implementations, not part of the current Maven build |
| [`Replica 3/`](Replica%203) | Department servers used by the current Maven build |

## Notes

- The normal, non-local configuration contains fixed remote endpoints. Use `-Dcourse.localDemo=true` with the local stack above; do not send test requests to remote endpoints unless you are authorized to use them and have safe test data.
- The project currently has no automated unit-test suite. `--smoke-test` is an integration check and requires the local services to be running.
