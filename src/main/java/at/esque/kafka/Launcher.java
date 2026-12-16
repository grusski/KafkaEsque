package at.esque.kafka;

import at.esque.kafka.serialization.logicaltypes.KafkaEsqueConversions;
import ch.qos.logback.classic.util.ContextInitializer;

import java.io.File;
import java.io.IOException;

public class Launcher {

    static {
        File logbackFile = new File(String.format(System.getProperty("user.home") + "/.kafkaesque/%s", "/logback.xml"));
        if (logbackFile.exists()) {
            System.setProperty(ContextInitializer.CONFIG_FILE_PROPERTY, logbackFile.getAbsolutePath());
        }
        KafkaEsqueConversions.load();
    }

    public static void main(String[] args) throws IOException {
        Main.main(args);
    }

}
