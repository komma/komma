package net.enilink.komma.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

class URIImplTest {
	@Test
	void hashCodeDistinguishesDuplicateSegments() {
		Set<Integer> hashes = new HashSet<>();
		Random random = new Random(200);
		for (int i = 0; i < 1000; i++) {
			int key = random.nextInt(Integer.MAX_VALUE);
			hashes.add(URIs.createURI("http://example.org/" + key + "/line/" + key + "/sensor").hashCode());
		}
		assertTrue(hashes.size() > 990, "Too many hash collisions: " + hashes.size());
	}

	@Test
	void hashCodeDependsOnSegmentOrder() {
		assertNotEquals(URIs.createURI("http://example.org/a/b/c").hashCode(),
				URIs.createURI("http://example.org/c/b/a").hashCode());
	}

	@Test
	void hashCodeDependsOnPartPosition() {
		assertNotEquals(URIs.createURI("http://example.org/a?x").hashCode(),
				URIs.createURI("http://example.org/a#x").hashCode());
	}

	@Test
	void equalUrisHaveEqualHashCodes() {
		URI a = URIs.createURI("HTTP://example.org/a/b?q#f");
		URI b = URIs.createURI("http://example.org/a/b?q#f");
		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());

		URI base = URIs.createURI("http://example.org/a");
		URI appended = base.appendSegment("b").appendQuery("q").appendFragment("f");
		assertEquals(URIs.createURI("http://example.org/a/b?q#f"), appended);
		assertEquals(URIs.createURI("http://example.org/a/b?q#f").hashCode(), appended.hashCode());

		URI opaque = URIs.createURI("urn:example:test");
		assertEquals(opaque, URIs.createURI("urn:example:test"));
		assertEquals(opaque.hashCode(), URIs.createURI("urn:example:test").hashCode());
	}
}
