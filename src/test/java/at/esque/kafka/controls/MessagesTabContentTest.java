package at.esque.kafka.controls;

import at.esque.kafka.topics.KafkaMessage;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class MessagesTabContentTest {

    @Test
    public void emptyFilterMatchesAllMessages() {
        KafkaMessage message = message(null, null);
        assertTrue(MessagesTabContent.createMessageFilter(null).test(message));
        assertTrue(MessagesTabContent.createMessageFilter("  ").test(message));
    }

    @Test
    public void searchesKeyAndValueWithoutCaseSensitivity() {
        KafkaMessage message = message("Order", "Payment failed");
        assertTrue(MessagesTabContent.createMessageFilter("ORDER").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("payment").test(message));
        assertFalse(MessagesTabContent.createMessageFilter("unknown").test(message));
    }

    @Test
    public void supportsAndOrAndNotAcrossFields() {
        KafkaMessage message = message("Order", "Payment failed");
        assertTrue(MessagesTabContent.createMessageFilter("order AND payment").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("order payment").test(message));
        assertFalse(MessagesTabContent.createMessageFilter("order AND missing").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("missing OR payment").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("missing | payment").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("order AND NOT missing").test(message));
        assertFalse(MessagesTabContent.createMessageFilter("order AND NOT payment").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("order !missing -other").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("missing OR order AND NOT other").test(message));
    }

    @Test
    public void handlesNullFieldsAndTreatsRegexCharactersLiterally() {
        KafkaMessage message = message(null, "value [test]");
        assertTrue(MessagesTabContent.createMessageFilter("[test]").test(message));
        assertFalse(MessagesTabContent.createMessageFilter("v.*").test(message));
        assertTrue(MessagesTabContent.createMessageFilter("NOT missing").test(message));
        assertFalse(MessagesTabContent.createMessageFilter("NOT value").test(message));
    }

    private KafkaMessage message(String key, String value) {
        KafkaMessage message = new KafkaMessage();
        message.setKey(key);
        message.setValue(value);
        return message;
    }
}
