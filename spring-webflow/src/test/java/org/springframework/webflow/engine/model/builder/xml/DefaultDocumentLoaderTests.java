package org.springframework.webflow.engine.model.builder.xml;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.w3c.dom.Document;
import org.xml.sax.SAXParseException;

public class DefaultDocumentLoaderTests {

	@TempDir
	Path tempDir;

	@Test
	public void testLoadDocument() throws Exception {
		ClassPathResource resource = new ClassPathResource("flow-empty.xml", getClass());
		Document document = new DefaultDocumentLoader().loadDocument(resource);
		assertEquals("flow", document.getDocumentElement().getLocalName());
	}

	@Test
	public void testLoadDocumentWithExternalEntity() throws Exception {
		Path secret = Files.writeString(this.tempDir.resolve("secret.txt"), "s3cr3t");
		String flow = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
				+ "<!DOCTYPE flow [<!ENTITY xxe SYSTEM \"" + secret.toUri() + "\">]>"
				+ "<flow xmlns=\"http://www.springframework.org/schema/webflow\">"
				+ "<view-state id=\"state\">&xxe;</view-state>"
				+ "</flow>";
		ByteArrayResource resource = new ByteArrayResource(flow.getBytes(StandardCharsets.UTF_8));
		SAXParseException ex = assertThrows(SAXParseException.class,
				() -> new DefaultDocumentLoader().loadDocument(resource));
		assertTrue(ex.getMessage().contains("DOCTYPE is disallowed"));
	}

}
