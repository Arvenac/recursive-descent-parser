import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java Main <source-file>");
            System.exit(1);
        }

        String source;
        try {
            source = Files.readString(Path.of(args[0]));
        } catch (IOException e) {
            System.err.println("Unable to read source file: " + e.getMessage());
            System.exit(1);
            return;
        }

        try {
            HawkScanner scanner = new HawkScanner(source);
            HawkParser parser = new HawkParser(scanner);
            parser.parseProgram();
        } catch (ScanException | ParseException e) {
            System.out.println(e.getMessage());
            System.exit(1);
        }
    }
}
