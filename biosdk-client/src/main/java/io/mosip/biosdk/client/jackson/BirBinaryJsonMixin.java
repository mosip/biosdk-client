package io.mosip.biosdk.client.jackson;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

/**
 * Mix-in that serializes {@link io.mosip.kernel.biometrics.entities.BIR}
 * {@code bdb} and {@code sb} as Base64 JSON strings.
 * <p>
 * Field-level {@code @JsonSerialize} on {@code BIR} still wins unless this
 * mix-in is registered on the BioSDK {@link com.fasterxml.jackson.databind.ObjectMapper}.
 * Deserialization is unchanged and still accepts int arrays or Base64.
 * </p>
 *
 * @since 1.4.1
 */
public abstract class BirBinaryJsonMixin {

	/**
	 * Biometric data block.
	 *
	 * @return BDB bytes
	 */
	@JsonSerialize(using = ByteArrayAsBase64Serializer.class)
	public abstract byte[] getBdb();

	/**
	 * Signed biometric block.
	 *
	 * @return SB bytes
	 */
	@JsonSerialize(using = ByteArrayAsBase64Serializer.class)
	public abstract byte[] getSb();
}
