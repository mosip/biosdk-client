package io.mosip.biosdk.client.test;

import io.mosip.biosdk.client.impl.spec_1_0.Client_V_1_0;
import io.mosip.kernel.biometrics.constant.BiometricType;
import io.mosip.kernel.biometrics.constant.ProcessedLevelType;
import io.mosip.kernel.biometrics.constant.PurposeType;
import io.mosip.kernel.biometrics.constant.QualityType;
import io.mosip.kernel.biometrics.entities.*;
import io.mosip.kernel.biometrics.model.QualityCheck;
import io.mosip.kernel.biometrics.model.Response;
import io.mosip.kernel.core.logger.spi.Logger;
import io.mosip.biosdk.client.config.LoggerConfig;
import io.mosip.kernel.biometrics.model.MatchDecision;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@EnabledIfSystemProperty(named = "biosdk.real.server", matches = "true")
class ClientRealServerTest {

	private static final String REAL_SERVER_URL = "http://localhost:9099/biosdk-service";
	private static final String SDK_SERVICE_PROPERTY = "mosip_biosdk_service";
	private static Logger logger = LoggerConfig.logConfig(ClientRealServerTest.class);
	private static String previousSdkServiceUrl;

	private Client_V_1_0 client;
	private BiometricRecord sampleRecord;

	@BeforeAll
	static void configureRealServer() {
		previousSdkServiceUrl = System.setProperty(SDK_SERVICE_PROPERTY, REAL_SERVER_URL);
		logger.info("Using real BioSDK server: {}", REAL_SERVER_URL);
	}

	@AfterAll
	static void restoreSdkServiceUrl() {
		if (previousSdkServiceUrl == null) {
			System.clearProperty(SDK_SERVICE_PROPERTY);
		} else {
			System.setProperty(SDK_SERVICE_PROPERTY, previousSdkServiceUrl);
		}
	}

	@BeforeEach
	void initClient() throws Exception {
		client = new Client_V_1_0();
		Map<String, String> initParams = new HashMap<>();
		initParams.put("format.url.test", REAL_SERVER_URL);
		io.mosip.kernel.biometrics.model.SDKInfo sdkInfo = client.init(initParams);
		assertNotNull(sdkInfo, "Init must succeed before tests");

		byte[] bdb = Files.readAllBytes(Paths.get("src/test/resources/info_left_index_auth_jp2000.iso"));

		QualityType qualityType = new QualityType();
		RegistryIDType algorithmType = new RegistryIDType("MOSIP", "ISO_FINGER_QUALITY_V1");
		qualityType.setAlgorithm(algorithmType);
		qualityType.setScore(85L);
		qualityType.setQualityCalculationFailed(null);

		BDBInfo bdbInfo = new BDBInfo.BDBInfoBuilder()
				.withIndex("1")
				.withEncryption(false)
				.withType(Collections.singletonList(BiometricType.FINGER))
				.withSubtype(Collections.singletonList("UNKNOWN"))
				.withLevel(ProcessedLevelType.RAW)
				.withPurpose(PurposeType.ENROLL)
				.withQuality(qualityType)
				.build();

		BIRInfo birInfo = new BIRInfo.BIRInfoBuilder()
				.withCreator("TestClient")
				.withIndex("1")
				.build();

		BIR bir = new BIR.BIRBuilder()
				.withBdb(bdb)
				.withBirInfo(birInfo)
				.withBdbInfo(bdbInfo)
				.build();

		sampleRecord = new BiometricRecord();
		sampleRecord.setSegments(Collections.singletonList(bir));
	}

	@Test
	@Order(0)
	@DisplayName("Test init() loads URLs, sets config params, and returns SDKInfo")
	void should_returnSdkInfoAndSetConfigProperty_when_initializedWithConfig() throws Exception {
		Map<String, String> initParams = new HashMap<>();
		// Ensure default URL is present (code falls back to default when format not specified)
		initParams.put("format.url.default", REAL_SERVER_URL);
		// Optional extra named format to prove multi-URL map works
		initParams.put("format.url.test", REAL_SERVER_URL);
		// Verify config.parameter.* becomes a system property
		initParams.put("config.parameter.sampleKey", "sampleValue");

		io.mosip.kernel.biometrics.model.SDKInfo info = client.init(initParams);

		assertNotNull(info, "SDKInfo should not be null");
		// These fields should typically be present; loosen if your server omits any
		assertNotNull(info.getApiVersion(), "API version should be set");
		assertNotNull(info.getSdkVersion(), "SDK version should be set");

		// Confirm config.parameter.* was applied as a System property
		assertEquals("sampleValue", System.getProperty("sampleKey"), "Config parameter should be set as system property");
	}

	@Test
	@Order(1)
	@DisplayName("Test extractTemplate() with real server")
	void should_returnTemplateSegments_when_extractingFromFingerprint() throws Exception {
		List<BiometricType> modalities = Collections.singletonList(BiometricType.FINGER);
		Response<BiometricRecord> response = client.extractTemplate(sampleRecord, modalities, null);

		assertNotNull(response);
		assertNotNull(response.getResponse());
		assertFalse(response.getResponse().getSegments().isEmpty());
		logger.info("✅ extractTemplate returned: {}", response);
	}

	@Test
	@Order(2)
	@DisplayName("Test segment() with real server")
	void should_returnBiometricRecord_when_segmentingFingerprint() throws Exception {
		List<BiometricType> modalities = Collections.singletonList(BiometricType.FINGER);
		Response<BiometricRecord> response = client.segment(sampleRecord, modalities, null);

		assertNotNull(response);
		assertNotNull(response.getResponse());
		logger.info("✅ segment returned: {}", response);
	}

	@Test
	@Order(3)
	@DisplayName("Test convertFormatV2() with real server")
	void should_returnBiometricRecord_when_convertingFingerprintToPng() throws Exception {
		Map<String, String> sourceParams = new HashMap<>();
		Map<String, String> targetParams = new HashMap<>();

		Response<BiometricRecord> response = client.convertFormatV2(
				sampleRecord,
				"ISO19794_4_2011",
				"IMAGE/PNG",
				sourceParams,
				targetParams,
				Collections.singletonList(BiometricType.FINGER)
		);

		assertNotNull(response);
		assertNotNull(response.getResponse());
		logger.info("✅ convertFormatV2 returned: {}", response);
	}

	@Test
	@Order(4)
	@DisplayName("Test match() with real server")
	void should_returnMatchDecisions_when_matchingFingerprintAgainstGallery() throws Exception {
		// Prepare gallery with one record (could duplicate sample for testing)
		BiometricRecord galleryRecord = new BiometricRecord();
		galleryRecord.setSegments(sampleRecord.getSegments());

		BiometricRecord[] galleryArray = new BiometricRecord[]{galleryRecord};

		List<BiometricType> modalities = Collections.singletonList(BiometricType.FINGER);

		Response<MatchDecision[]> response = client.match(
				sampleRecord,
				galleryArray,
				modalities,
				null
		);

		assertNotNull(response, "Match response should not be null");
		assertNotNull(response.getResponse(), "MatchDecision array should not be null");
		assertTrue(response.getResponse().length > 0, "At least one MatchDecision expected");

		logger.info("✅ match response: {}", Arrays.toString(response.getResponse()));
	}

	@Test
	@Order(5)
	@DisplayName("Test checkQuality() with real server")
	void should_returnQualityCheck_when_checkingFingerprintQuality() throws Exception {
		Response<QualityCheck> response = client.checkQuality(
				sampleRecord,
				Collections.singletonList(BiometricType.FINGER),
				null
		);

		assertNotNull(response);
		assertNotNull(response.getResponse());
		logger.info("✅ checkQuality response: ", response.getResponse());
	}
}