## Hawk Parser

Code is built in Java

- Temurin (Adoptium) JDK 25 or later required to run.
- Cannot stress enough that older JREs (e.g., 1.8) cannot run the generated class files.

### Build

Open PowerShell

cd "C:\...\Recursive Descent Parser\src"

then

javac *.java (generates class files)


### Run

Provide a source file (e.g., `samples\testcase1.txt`) and run from the same directory:

 Example: "java Main samples\testcase1.txt"

Successful programs print the rule trace; erroneous programs print rules up to the failure point and then the error message.