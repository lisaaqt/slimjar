//
// MIT License
//
// Copyright (c) 2021 Vaishnav Anil
//
// Permission is hereby granted, free of charge, to any person obtaining a copy
// of this software and associated documentation files (the "Software"), to deal
// in the Software without restriction, including without limitation the rights
// to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
// copies of the Software, and to permit persons to whom the Software is
// furnished to do so, subject to the following conditions:
//
// The above copyright notice and this permission notice shall be included in all
// copies or substantial portions of the Software.
//
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
// IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
// FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
// AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
// LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
// OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
// SOFTWARE.
//

package dev.lisaa.slimjar.injector.helper;

import dev.lisaa.slimjar.downloader.DependencyDownloader;
import dev.lisaa.slimjar.downloader.DependencyDownloaderFactory;
import dev.lisaa.slimjar.downloader.output.DependencyOutputWriterFactory;
import dev.lisaa.slimjar.downloader.output.OutputWriterFactory;
import dev.lisaa.slimjar.downloader.strategy.FilePathStrategy;
import dev.lisaa.slimjar.downloader.verify.DependencyVerifierFactory;
import dev.lisaa.slimjar.injector.DependencyInjectorFactory;
import dev.lisaa.slimjar.relocation.Relocator;
import dev.lisaa.slimjar.relocation.RelocatorFactory;
import dev.lisaa.slimjar.relocation.helper.RelocationHelper;
import dev.lisaa.slimjar.relocation.helper.RelocationHelperFactory;
import dev.lisaa.slimjar.resolver.DependencyResolver;
import dev.lisaa.slimjar.resolver.DependencyResolverFactory;
import dev.lisaa.slimjar.resolver.ResolutionResult;
import dev.lisaa.slimjar.resolver.data.DependencyData;
import dev.lisaa.slimjar.resolver.data.Repository;
import dev.lisaa.slimjar.resolver.enquirer.RepositoryEnquirerFactory;
import dev.lisaa.slimjar.resolver.mirrors.MirrorSelector;
import dev.lisaa.slimjar.resolver.reader.dependency.DependencyDataProviderFactory;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.NoSuchAlgorithmException;
import java.util.Collection;
import java.util.Map;

public final class InjectionHelperFactory {
    private final Path downloadDirectoryPath;
    private final RelocatorFactory relocatorFactory;
    private final RelocationHelperFactory relocationHelperFactory;
    private final DependencyResolverFactory resolverFactory;
    private final RepositoryEnquirerFactory enquirerFactory;
    private final DependencyDownloaderFactory downloaderFactory;
    private final DependencyVerifierFactory verifier;
    private final MirrorSelector mirrorSelector;

    public InjectionHelperFactory(Path downloadDirectoryPath, RelocatorFactory relocatorFactory, DependencyDataProviderFactory dataProviderFactory, RelocationHelperFactory relocationHelperFactory, DependencyInjectorFactory injectorFactory, DependencyResolverFactory resolverFactory, RepositoryEnquirerFactory enquirerFactory, DependencyDownloaderFactory downloaderFactory, DependencyVerifierFactory verifier, MirrorSelector mirrorSelector) {
        this.downloadDirectoryPath = downloadDirectoryPath;
        this.relocatorFactory = relocatorFactory;
        this.relocationHelperFactory = relocationHelperFactory;
        this.resolverFactory = resolverFactory;
        this.enquirerFactory = enquirerFactory;
        this.downloaderFactory = downloaderFactory;
        this.verifier = verifier;
        this.mirrorSelector = mirrorSelector;
    }

    public InjectionHelper create(final DependencyData data, final Map<String, ResolutionResult> preResolvedResults) throws IOException, NoSuchAlgorithmException, URISyntaxException {
        final Collection<Repository> repositories = mirrorSelector
                .select(data.getRepositories(), data.getMirrors());
        final Relocator relocator = relocatorFactory.create(data.getRelocations());
        final RelocationHelper relocationHelper = relocationHelperFactory.create(relocator);
        final FilePathStrategy filePathStrategy = FilePathStrategy.createDefault(downloadDirectoryPath.toFile());
        final OutputWriterFactory outputWriterFactory = new DependencyOutputWriterFactory(filePathStrategy);
        final DependencyResolver resolver = resolverFactory.create(repositories, preResolvedResults, enquirerFactory);
        final DependencyDownloader downloader = downloaderFactory.create(outputWriterFactory, resolver, verifier.create(resolver));
        return new InjectionHelper(downloader, relocationHelper);
    }
}
