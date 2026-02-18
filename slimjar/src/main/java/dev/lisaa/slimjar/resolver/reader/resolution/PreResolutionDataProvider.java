package dev.lisaa.slimjar.resolver.reader.resolution;

import dev.lisaa.slimjar.resolver.ResolutionResult;

import java.io.IOException;
import java.util.Map;

@FunctionalInterface
public interface PreResolutionDataProvider {
    Map<String, ResolutionResult> get() throws IOException, ReflectiveOperationException;
}
