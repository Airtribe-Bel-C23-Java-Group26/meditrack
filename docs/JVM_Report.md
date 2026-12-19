# JVM Report

## 1. Overview

Java source files are compiled by `javac` into platform-independent bytecode (`.class` files). The Java Virtual Machine (JVM) loads and verifies the bytecode, manages runtime memory, and executes it on the host operating system and processor.

## 2. Class Loader

The class-loading subsystem locates class bytecode and makes classes available to the runtime. The standard loading phases are loading, linking (verification, preparation and resolution), and initialization.

The built-in loader hierarchy commonly includes:

- **Bootstrap Class Loader:** loads core Java runtime classes.
- **Platform Class Loader:** loads platform modules and libraries.
- **Application/System Class Loader:** loads classes from the application class path or module path, including MediTrack classes.

A class is initialized once by a given class loader. This is when static field initializers and static initialization blocks execute. MediTrack's `Constants` class uses a static block to construct shared data paths.

## 3. Runtime Data Areas

The JVM defines runtime memory areas with different responsibilities:

- **Heap:** shared runtime area where objects and arrays are allocated. MediTrack objects such as `Patient`, `Doctor` and `Appointment` are allocated here. The garbage collector can reclaim unreachable objects.
- **Java Virtual Machine Stack:** each thread has its own stack. Method calls create frames containing local variables, operand stacks and bookkeeping information. Local primitive variables and object references may be stored in frames; the objects themselves normally reside on the heap.
- **Method Area:** shared area for class-level structures, runtime constant pools, method metadata and code. The HotSpot implementation uses Metaspace for class metadata.
- **PC Register:** each thread has its own program-counter register, which identifies the current JVM instruction being executed (or is undefined while executing a native method).
- **Native Method Stacks:** support execution of native methods where required by the implementation.

## 4. Execution Engine

After class loading and verification, the execution engine runs bytecode. It may interpret bytecode instructions, compile frequently executed code into native machine code, and cooperate with garbage collection and other runtime services.

## 5. Interpreter vs JIT Compiler

- **Interpreter:** executes bytecode instruction-by-instruction. It can begin execution quickly but repeatedly interpreting hot code can be slower.
- **Just-In-Time (JIT) compiler:** identifies frequently executed code and compiles it into native machine code. The runtime can optimize hot paths using observed execution behavior. Compilation has a startup cost but can improve sustained performance.

The JVM can use both: code may initially be interpreted and later compiled when it becomes sufficiently hot.

## 6. Write Once, Run Anywhere

Java's portability goal comes from compiling source into standardized bytecode rather than directly into one processor's instruction set. A compatible JVM for each target platform executes that bytecode. Therefore the same compiled application can run across supported operating systems and processors without recompiling the application source, subject to compatible Java versions and platform-specific dependencies.

## 7. MediTrack examples

- `Constants` demonstrates class initialization through `static` fields and a static block.
- `IdGenerator` demonstrates a singleton and thread-safe atomic counters.
- `DataStore<T>` demonstrates synchronized access to shared in-memory data.
- `AppointmentService` demonstrates service calls and object interaction at runtime.
- Maven compiles the application using Java 17 language/API compatibility (`--release 17`).

## 8. Conclusion

The JVM provides class loading, bytecode verification, managed runtime memory and a mixed interpreter/JIT execution engine. These features allow Java applications such as MediTrack to remain portable while benefiting from runtime optimization and garbage collection.
