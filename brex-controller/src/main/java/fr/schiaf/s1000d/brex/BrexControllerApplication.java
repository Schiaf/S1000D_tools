package fr.schiaf.s1000d.brex;

import net.sf.saxon.s9api.Processor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Point d'entrée du contrôleur BREX S1000D en ligne de commande.
 */
@SpringBootApplication
public class BrexControllerApplication {

    /**
     * Lance l'application et transmet le code de sortie du contrôle au processus.
     *
     * @param args arguments de la ligne de commande
     */
    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(BrexControllerApplication.class, args)));
    }

    /**
     * Processeur Saxon partagé pour le parsing XML et l'évaluation XPath 2/3.
     *
     * @return processeur Saxon-HE
     */
    @Bean
    public Processor saxonProcessor() {
        return new Processor(false);
    }
}
