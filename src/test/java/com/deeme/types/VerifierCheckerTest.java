package com.deeme.types;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.security.PublicKey;
import java.security.cert.Certificate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class VerifierCheckerTest {

    private static Method method(String name, Class<?>... parameters) throws Exception {
        Method method = VerifierChecker.class.getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    private static byte[] popcornKey() throws Exception {
        Field field = VerifierChecker.class.getDeclaredField("POPCORN_PUB");
        field.setAccessible(true);
        return (byte[]) field.get(null);
    }

    private static boolean signatureRelated(String name) throws Exception {
        return (Boolean) method("signatureRelated", String.class).invoke(null, name);
    }

    @Test
    void theUtilityClassCannotBeInstantiated() throws Exception {
        Constructor<VerifierChecker> constructor = VerifierChecker.class.getDeclaredConstructor();
        constructor.setAccessible(true);

        InvocationTargetException error = assertThrows(InvocationTargetException.class, constructor::newInstance);

        assertTrue(error.getCause() instanceof IllegalStateException);
        assertEquals("Utility class", error.getCause().getMessage());
    }

    @Test
    void theManifestAndSignatureFilesAreSignatureRelated() throws Exception {
        assertTrue(signatureRelated("META-INF/MANIFEST.MF"));
        assertTrue(signatureRelated("META-INF/"));
        assertTrue(signatureRelated("META-INF/SIG-FOO"));
        assertTrue(signatureRelated("META-INF/MY.SF"));
        assertTrue(signatureRelated("META-INF/MY.DSA"));
        assertTrue(signatureRelated("META-INF/MY.RSA"));
        assertTrue(signatureRelated("META-INF/MY.EC"));
    }

    @Test
    void signatureFilesInsideFoldersAreNotSignatureRelated() throws Exception {
        assertFalse(signatureRelated("META-INF/SIG-X/Y"));
        assertFalse(signatureRelated("META-INF/A/B.SF"));
    }

    @Test
    void normalClassFilesAreNotSignatureRelated() throws Exception {
        assertFalse(signatureRelated("com/deeme/Plugin.class"));
        assertFalse(signatureRelated("META-INF/services/file"));
        assertFalse(signatureRelated("MANIFEST.MF"));
    }

    @Test
    void classesWithoutCertificatesAreNotSigned() throws Exception {
        Method check = method("checkCertificates", Certificate[].class, Set.class);

        assertNull(check.invoke(null, null, new HashSet<>()));
        assertNull(check.invoke(null, new Certificate[0], new HashSet<>()));
    }

    @Test
    void thePopcornKeyIsAcceptedAndRemembered() throws Exception {
        Method check = method("checkCertificates", Certificate[].class, Set.class);
        Certificate certificate = mock(Certificate.class);
        PublicKey key = mock(PublicKey.class);
        when(certificate.getPublicKey()).thenReturn(key);
        when(key.getEncoded()).thenReturn(popcornKey());

        Set<Certificate> allowed = new HashSet<>();
        assertEquals(true, check.invoke(null, new Certificate[] { certificate }, allowed));
        assertEquals(true, check.invoke(null, new Certificate[] { certificate }, allowed));
        assertTrue(allowed.contains(certificate));
    }

    @Test
    void aCertificateWithAnotherKeyIsRejected() throws Exception {
        Method check = method("checkCertificates", Certificate[].class, Set.class);
        Certificate certificate = mock(Certificate.class);
        PublicKey key = mock(PublicKey.class);
        when(certificate.getPublicKey()).thenReturn(key);
        when(key.getEncoded()).thenReturn(new byte[] { 1, 2, 3 });

        assertEquals(false, check.invoke(null, new Certificate[] { certificate }, new HashSet<>()));
    }

    @Test
    void aKnownCertificateIsAcceptedAgain() throws Exception {
        Method check = method("checkCertificates", Certificate[].class, Set.class);
        Certificate certificate = mock(Certificate.class);
        Set<Certificate> allowed = new HashSet<>(Arrays.asList(certificate));

        assertEquals(true, check.invoke(null, new Certificate[] { certificate }, allowed));
    }

    @Test
    void aClassLoadedFromADirectoryCanNotBeVerified() throws Exception {
        Method findPathJar = method("findPathJar", Class.class);

        InvocationTargetException error = assertThrows(InvocationTargetException.class,
                () -> findPathJar.invoke(null, VerifierChecker.class));

        assertTrue(error.getCause() instanceof IllegalStateException);
        assertTrue(error.getCause().getMessage().contains("directory"));
    }
}
