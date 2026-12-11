/*
 * Copyright (C) 2025 Alberto Irurueta Carro (alberto@irurueta.com)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.irurueta.hermes;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests for {@link BuildInfo}.
 */
class BuildInfoTest {

    /**
     * Verifies that consecutive calls return the same cached instance.
     */
    @Test
    void getInstance_whenCalledTwice_returnsSameInstance() {
        final var info1 = BuildInfo.getInstance();
        final var info2 = BuildInfo.getInstance();

        assertSame(info1, info2);
    }

    /**
     * Verifies that the build number is the one in the build properties, which may be missing outside CI.
     */
    @Test
    void getBuildNumber_whenBuildInfoIsLoaded_returnsValueFromProperties() throws IOException {
        final var info = BuildInfo.getInstance();

        assertEquals(loadProperty("BUILD_NUMBER"), info.getBuildNumber());
    }

    /**
     * Verifies that the commit is the one in the build properties, which may be missing outside CI.
     */
    @Test
    void getCommit_whenBuildInfoIsLoaded_returnsValueFromProperties() throws IOException {
        final var info = BuildInfo.getInstance();

        assertEquals(loadProperty("COMMIT"), info.getCommit());
    }

    /**
     * Verifies that the branch is the one in the build properties, which may be missing outside CI.
     */
    @Test
    void getBranch_whenBuildInfoIsLoaded_returnsValueFromProperties() throws IOException {
        final var info = BuildInfo.getInstance();

        assertEquals(loadProperty("BRANCH"), info.getBranch());
    }

    /**
     * Verifies that the build timestamp is available.
     */
    @Test
    void getBuildTimestamp_whenBuildInfoIsLoaded_returnsValue() {
        final var info = BuildInfo.getInstance();

        final var buildTimestamp = info.getBuildTimestamp();

        assertNotNull(buildTimestamp);
        Logger.getGlobal().log(Level.INFO, "Build timestamp: {0}", buildTimestamp);
    }

    /**
     * Verifies that the group id is available.
     */
    @Test
    void getGroupId_whenBuildInfoIsLoaded_returnsValue() {
        final var info = BuildInfo.getInstance();

        final var groupId = info.getGroupId();

        assertNotNull(groupId);
        Logger.getGlobal().log(Level.INFO, "Group ID: {0}", groupId);
    }

    /**
     * Verifies that the artifact id is available.
     */
    @Test
    void getArtifactId_whenBuildInfoIsLoaded_returnsValue() {
        final var info = BuildInfo.getInstance();

        final var artifactId = info.getArtifactId();

        assertNotNull(artifactId);
        Logger.getGlobal().log(Level.INFO, "Artifact ID: {0}", artifactId);
    }

    /**
     * Verifies that the version is available.
     */
    @Test
    void getVersion_whenBuildInfoIsLoaded_returnsValue() {
        final var info = BuildInfo.getInstance();

        final var version = info.getVersion();

        assertNotNull(version);
        Logger.getGlobal().log(Level.INFO, "Version: {0}", version);
    }

    /**
     * Loads a property from the generated build properties file.
     *
     * @param key key of the property.
     * @return value of the property, or null if it is missing.
     * @throws IOException if the file cannot be read.
     */
    private static String loadProperty(final String key) throws IOException {
        try (var stream = BuildInfo.class.getResourceAsStream("build-info.properties")) {
            final var properties = new Properties();
            properties.load(stream);
            return properties.getProperty(key);
        }
    }
}
