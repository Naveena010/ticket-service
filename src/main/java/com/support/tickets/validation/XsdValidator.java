package com.support.tickets.validation;

import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.Schema;
import javax.xml.validation.SchemaFactory;
import javax.xml.validation.Validator;
import java.io.IOException;
import java.io.StringReader;

@Component
public class XsdValidator {

    private final Schema schema;

    public XsdValidator() throws SAXException {
        SchemaFactory factory = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        // Load ticket.xsd from classpath
        schema = factory.newSchema(
                getClass().getClassLoader().getResource("ticket.xsd")
        );
    }

    // Returns null if valid, or an error message if invalid
    public String validate(String xml) {
        try {
            Validator validator = schema.newValidator();
            validator.validate(new StreamSource(new StringReader(xml)));
            return null; // valid
        } catch (SAXException | IOException e) {
            return "XML validation failed: " + e.getMessage();
        }
    }
}