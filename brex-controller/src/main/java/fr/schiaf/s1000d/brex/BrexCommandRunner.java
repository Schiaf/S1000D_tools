package fr.schiaf.s1000d.brex;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.stereotype.Component;
import picocli.CommandLine;

/**
 * Exécute la commande picocli au démarrage et expose son code de sortie à Spring Boot.
 */
@Component
public class BrexCommandRunner implements CommandLineRunner, ExitCodeGenerator {

    private final BrexCommand command;
    private int exitCode;

    /**
     * @param command commande picocli à exécuter
     */
    public BrexCommandRunner(BrexCommand command) {
        this.command = command;
    }

    @Override
    public void run(String... args) {
        CommandLine commandLine = new CommandLine(command);
        // Par défaut picocli renvoie 1 sur exception, code réservé aux violations.
        commandLine.setExecutionExceptionHandler((exception, cmd, parseResult) -> {
            cmd.getErr().println("Erreur inattendue : " + exception);
            return BrexCommand.EXIT_ERROR;
        });
        exitCode = commandLine.execute(args);
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
