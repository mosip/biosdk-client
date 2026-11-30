package io.mosip.biosdk.client.test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Base64;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.mosip.biosdk.client.dto.ExtractTemplateRequestDto;
import io.mosip.biosdk.client.jackson.ByteArrayAsBase64Serializer;
import io.mosip.biosdk.client.utils.Util;
import io.mosip.kernel.biometrics.entities.BIR;
import io.mosip.kernel.biometrics.entities.BiometricRecord;

/**
 * BIR {@code bdb}/{@code sb} must be Base64 JSON on the BioSDK HTTP mapper, not
 * int arrays.
 */
class BirJsonSerializationTest {

	private static final byte[] SAMPLE = new byte[] { 70, 65, 67 };

	@Test
	void bdbAndSbSerializeAsBase64Strings() throws Exception {
		BIR bir = new BIR.BIRBuilder().withBdb(SAMPLE).withSb(SAMPLE).build();
		ObjectMapper mapper = Util.getObjectMapper();
		JsonNode node = mapper.readTree(mapper.writeValueAsBytes(bir));

		assertTrue(node.get("bdb").isTextual());
		assertTrue(node.get("sb").isTextual());
		assertFalse(node.get("bdb").isArray());
		assertEquals(Base64.getEncoder().encodeToString(SAMPLE), node.get("bdb").asText());
		assertEquals(Base64.getEncoder().encodeToString(SAMPLE), node.get("sb").asText());
	}

	@Test
	void extractTemplatePayloadDoesNotUseIntArrayBdb() throws Exception {
		BIR bir = new BIR.BIRBuilder().withBdb(SAMPLE).build();
		BiometricRecord sample = new BiometricRecord();
		sample.setSegments(java.util.List.of(bir));
		ExtractTemplateRequestDto dto = new ExtractTemplateRequestDto();
		dto.setSample(sample);

		JsonNode root = Util.getObjectMapper().readTree(Util.getObjectMapper().writeValueAsBytes(dto));
		JsonNode bdb = root.at("/sample/segments/0/bdb");
		assertTrue(bdb.isTextual(), () -> "expected Base64 bdb, got: " + bdb);
		assertEquals(Base64.getEncoder().encodeToString(SAMPLE), bdb.asText());
	}

	@Test
	void bdbStillDeserializesIntArrayAndBase64() throws Exception {
		ObjectMapper mapper = Util.getObjectMapper();
		BIR fromInts = mapper.readValue("{\"bdb\":[70,65,67]}", BIR.class);
		BIR fromB64 = mapper.readValue("{\"bdb\":\"RkFD\"}", BIR.class);
		assertArrayEquals(SAMPLE, fromInts.getBdb());
		assertArrayEquals(SAMPLE, fromB64.getBdb());
	}

	@Test
	void serializerWritesNullAndEmpty() throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		mapper.addMixIn(BIR.class, io.mosip.biosdk.client.jackson.BirBinaryJsonMixin.class);
		BIR empty = new BIR.BIRBuilder().withBdb(new byte[0]).build();
		JsonNode emptyNode = mapper.readTree(mapper.writeValueAsBytes(empty));
		assertEquals("", emptyNode.get("bdb").asText());

		ByteArrayAsBase64Serializer serializer = new ByteArrayAsBase64Serializer();
		assertEquals(byte[].class, serializer.handledType());

		BIR noBdb = new BIR();
		JsonNode nullNode = mapper.readTree(mapper.writeValueAsBytes(noBdb));
		assertTrue(nullNode.get("bdb") == null || nullNode.get("bdb").isNull());
		assertNull(noBdb.getBdb());
		assertEquals(ByteArrayAsBase64Serializer.class, serializer.getClass());
	}
}
