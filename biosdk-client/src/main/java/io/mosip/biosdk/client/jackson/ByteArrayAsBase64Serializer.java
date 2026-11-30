package io.mosip.biosdk.client.jackson;

import java.io.IOException;
import java.util.Base64;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;

/**
 * Writes {@code byte[]} as a single-line Base64 JSON string instead of a JSON
 * int array.
 * <p>
 * {@code BIR.bdb} / {@code BIR.sb} default to int-array JSON, which is about
 * 3–4× larger and expensive to build on extract/match/quality POSTs. The Bio-SDK
 * {@code IntArrayToByteArrayDeserializer} already accepts Base64 strings.
 * </p>
 *
 * @since 1.4.1
 */
public class ByteArrayAsBase64Serializer extends StdSerializer<byte[]> {

	/** Reused encoder; no line wraps. */
	private static final Base64.Encoder ENCODER = Base64.getEncoder();

	/**
	 * Handles {@code byte[]} values.
	 */
	public ByteArrayAsBase64Serializer() {
		super(byte[].class);
	}

	/**
	 * Writes {@code null}, or a Base64 string for {@code value}.
	 *
	 * @param value    biometric bytes, or {@code null}
	 * @param gen      JSON generator
	 * @param provider serializer provider
	 * @throws IOException if writing JSON fails
	 */
	@Override
	public void serialize(byte[] value, JsonGenerator gen, SerializerProvider provider) throws IOException {
		if (value == null) {
			gen.writeNull();
			return;
		}
		gen.writeString(ENCODER.encodeToString(value));
	}
}
