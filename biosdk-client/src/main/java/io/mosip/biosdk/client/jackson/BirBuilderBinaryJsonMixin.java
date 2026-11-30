package io.mosip.biosdk.client.jackson;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import io.mosip.kernel.biometrics.entities.BIR;

/**
 * Mix-in for {@link BIR.BIRBuilder} so builder-backed {@code bdb}/{@code sb}
 * serialize as Base64, matching {@link BirBinaryJsonMixin}.
 *
 * @since 1.4.1
 */
public abstract class BirBuilderBinaryJsonMixin {

	/**
	 * Builder setter for the biometric data block.
	 *
	 * @param bdb BDB bytes
	 * @return this builder
	 */
	@JsonSerialize(using = ByteArrayAsBase64Serializer.class)
	public abstract BIR.BIRBuilder withBdb(byte[] bdb);

	/**
	 * Builder setter for the signed biometric block.
	 *
	 * @param sb SB bytes
	 * @return this builder
	 */
	@JsonSerialize(using = ByteArrayAsBase64Serializer.class)
	public abstract BIR.BIRBuilder withSb(byte[] sb);
}
