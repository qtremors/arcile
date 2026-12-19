package dev.qtremors.arcile.core.storage.data.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.qtremors.arcile.core.storage.data.DefaultFolderStatsStore
import dev.qtremors.arcile.core.storage.data.DefaultArchivePathResolver
import dev.qtremors.arcile.core.storage.data.DefaultSaveDestinationBrowser
import dev.qtremors.arcile.core.storage.data.DefaultImageCatalogRepository
import dev.qtremors.arcile.core.storage.data.DefaultStorageCleanerScanner
import dev.qtremors.arcile.core.storage.data.DefaultStorageMutationNotifier
import dev.qtremors.arcile.core.storage.data.DefaultStorageUsageScanner
import dev.qtremors.arcile.core.storage.data.DefaultStorageWorkCoordinator
import dev.qtremors.arcile.core.storage.data.FolderStatsStore
import dev.qtremors.arcile.core.storage.data.DefaultArchiveRepository
import dev.qtremors.arcile.core.storage.data.DefaultClipboardRepository
import dev.qtremors.arcile.core.storage.data.DefaultFileBrowserRepository
import dev.qtremors.arcile.core.storage.data.DefaultFileMutationRepository
import dev.qtremors.arcile.core.storage.data.DefaultStorageQueryRepository
import dev.qtremors.arcile.core.storage.data.DefaultAudioLibraryRepository
import dev.qtremors.arcile.core.storage.data.DefaultTrashRepository
import dev.qtremors.arcile.core.storage.data.DefaultVolumeRepository
import dev.qtremors.arcile.core.storage.data.MediaFolderReindexer
import dev.qtremors.arcile.core.storage.data.MutationFinalizer
import dev.qtremors.arcile.core.storage.data.DefaultMutationJournal
import dev.qtremors.arcile.core.storage.data.MutationJournal
import dev.qtremors.arcile.core.storage.data.StorageClassificationRepository
import dev.qtremors.arcile.core.storage.data.RecentFilesSnapshotStore
import dev.qtremors.arcile.core.storage.data.StorageCleanerSnapshotStore
import dev.qtremors.arcile.core.storage.data.StorageUsageSnapshotStore
import dev.qtremors.arcile.core.storage.data.DefaultThumbnailCacheStore
import dev.qtremors.arcile.core.storage.data.ThumbnailCacheStore
import dev.qtremors.arcile.core.storage.data.db.ArcileDatabase
import dev.qtremors.arcile.core.storage.data.db.CategorySummaryDao
import dev.qtremors.arcile.core.storage.data.db.FolderStatsDao
import dev.qtremors.arcile.core.storage.data.db.RecentFilesSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.StorageCleanerSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.StorageNodeDao
import dev.qtremors.arcile.core.storage.data.db.StorageUsageSnapshotDao
import dev.qtremors.arcile.core.storage.data.db.ThumbnailDao
import dev.qtremors.arcile.core.storage.data.manager.DefaultArchiveManager
import dev.qtremors.arcile.core.storage.data.manager.DefaultTrashManager
import dev.qtremors.arcile.core.storage.data.manager.TrashManager
import dev.qtremors.arcile.core.storage.data.provider.DefaultVolumeProvider
import dev.qtremors.arcile.core.storage.data.provider.DefaultRootStorageUsageProvider
import dev.qtremors.arcile.core.storage.data.provider.RootStorageUsageProvider
import dev.qtremors.arcile.core.storage.data.provider.VolumeProvider
import dev.qtremors.arcile.core.storage.data.source.DefaultFileSystemDataSource
import dev.qtremors.arcile.core.storage.data.source.DefaultStorageQueryClient
import dev.qtremors.arcile.core.storage.data.source.FileSystemDataSource
import dev.qtremors.arcile.core.storage.data.source.StorageQueryClient
import dev.qtremors.arcile.core.storage.domain.ArchiveManager
import dev.qtremors.arcile.core.storage.domain.ArchivePathResolver
import dev.qtremors.arcile.core.storage.domain.SaveDestinationBrowser
import dev.qtremors.arcile.core.storage.domain.ArchiveRepository
import dev.qtremors.arcile.core.storage.domain.ClipboardRepository
import dev.qtremors.arcile.core.storage.domain.FileBrowserRepository
import dev.qtremors.arcile.core.storage.domain.FileMutationRepository
import dev.qtremors.arcile.core.storage.domain.ImageCatalogRepository
import dev.qtremors.arcile.core.storage.domain.SearchRepository
import dev.qtremors.arcile.core.storage.domain.AudioLibraryRepository
import dev.qtremors.arcile.core.storage.domain.StorageAnalyticsRepository
import dev.qtremors.arcile.core.storage.domain.StorageClassificationStore
import dev.qtremors.arcile.core.storage.domain.StorageCleanerScanner
import dev.qtremors.arcile.core.storage.domain.StorageMutationFinalizer
import dev.qtremors.arcile.core.storage.domain.StorageMutationNotifier
import dev.qtremors.arcile.core.storage.domain.StorageUsageScanner
import dev.qtremors.arcile.core.storage.domain.StorageWorkCoordinator
import dev.qtremors.arcile.core.storage.domain.TrashRepository
import dev.qtremors.arcile.core.storage.domain.VolumeRepository
import dev.qtremors.arcile.core.runtime.di.ApplicationScope
import dev.qtremors.arcile.core.runtime.di.ArcileDispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object StorageDataModule {

    @Provides
    @Singleton
    fun provideArcileDispatchers(): ArcileDispatchers = ArcileDispatchers.Standard

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(dispatchers: ArcileDispatchers): CoroutineScope {
        return CoroutineScope(SupervisorJob() + dispatchers.io)
    }

    @Provides
    @Singleton
    fun provideArchivePathResolver(
        dispatchers: ArcileDispatchers
    ): ArchivePathResolver = DefaultArchivePathResolver(dispatchers)

    @Provides
    @Singleton
    fun provideSaveDestinationBrowser(
        dispatchers: ArcileDispatchers
    ): SaveDestinationBrowser = DefaultSaveDestinationBrowser(dispatchers)

    @Provides
    @Singleton
    fun provideArcileDatabase(
        @ApplicationContext context: Context
    ): ArcileDatabase {
        return ArcileDatabase.getInstance(context)
    }

    @Provides
    @Singleton
    fun provideFolderStatsDao(database: ArcileDatabase): FolderStatsDao =
        database.folderStatsDao()

    @Provides
    @Singleton
    fun provideStorageNodeDao(database: ArcileDatabase): StorageNodeDao =
        database.storageNodeDao()

    @Provides
    @Singleton
    fun provideCategorySummaryDao(database: ArcileDatabase): CategorySummaryDao =
        database.categorySummaryDao()

    @Provides
    @Singleton
    fun provideThumbnailDao(database: ArcileDatabase): ThumbnailDao =
        database.thumbnailDao()

    @Provides
    @Singleton
    fun provideRecentFilesSnapshotDao(database: ArcileDatabase): RecentFilesSnapshotDao =
        database.recentFilesSnapshotDao()

    @Provides
    @Singleton
    fun provideStorageUsageSnapshotDao(database: ArcileDatabase): StorageUsageSnapshotDao =
        database.storageUsageSnapshotDao()

    @Provides
    @Singleton
    fun provideStorageCleanerSnapshotDao(database: ArcileDatabase): StorageCleanerSnapshotDao =
        database.storageCleanerSnapshotDao()

    @Provides
    @Singleton
    fun provideThumbnailCacheStore(store: DefaultThumbnailCacheStore): ThumbnailCacheStore = store

    @Provides
    @Singleton
    fun provideStorageClassificationRepository(
        @ApplicationContext context: Context
    ): StorageClassificationRepository {
        return StorageClassificationRepository(context)
    }

    @Provides
    @Singleton
    fun provideStorageClassificationStore(
        repository: StorageClassificationRepository
    ): StorageClassificationStore {
        return repository
    }

    @Provides
    @Singleton
    fun provideVolumeProvider(
        @ApplicationContext context: Context,
        classificationRepository: StorageClassificationRepository,
        @ApplicationScope applicationScope: CoroutineScope,
        dispatchers: ArcileDispatchers
    ): VolumeProvider {
        return DefaultVolumeProvider(context, classificationRepository, applicationScope, dispatchers)
    }

    @Provides
    @Singleton
    fun provideRootStorageUsageProvider(): RootStorageUsageProvider =
        DefaultRootStorageUsageProvider()

    @Provides
    @Singleton
    fun provideStorageQueryClient(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        categorySummaryDao: CategorySummaryDao,
        dispatchers: ArcileDispatchers
    ): StorageQueryClient {
        return DefaultStorageQueryClient(context, volumeProvider, categorySummaryDao, dispatchers)
    }

    @Provides
    @Singleton
    fun provideTrashManager(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        mutationFinalizer: MutationFinalizer,
        mutationJournal: MutationJournal,
        dispatchers: ArcileDispatchers
    ): TrashManager {
        return DefaultTrashManager(
            context,
            volumeProvider,
            mutationFinalizer,
            dispatchers = dispatchers,
            mutationJournal = mutationJournal
        )
    }

    @Provides
    @Singleton
    fun provideArchiveManager(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        mutationFinalizer: MutationFinalizer,
        mutationJournal: MutationJournal,
        dispatchers: ArcileDispatchers
    ): ArchiveManager {
        return DefaultArchiveManager(
            volumeProvider,
            mutationFinalizer,
            dispatchers = dispatchers,
            mutationJournal = mutationJournal,
            // Where files opened from inside an archive are staged (ExternalFileAccessHelper.archiveEntryStagingDir),
            // so an archive found inside another can be browsed in turn.
            readOnlyRoots = listOf(java.io.File(context.cacheDir, "external_access/archive_entry").absolutePath)
        )
    }

    @Provides
    @Singleton
    fun provideFileSystemDataSource(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        mutationFinalizer: MutationFinalizer,
        mutationJournal: MutationJournal,
        storageNodeDao: StorageNodeDao,
        dispatchers: ArcileDispatchers
    ): FileSystemDataSource {
        return DefaultFileSystemDataSource(
            context,
            volumeProvider,
            mutationFinalizer,
            dispatchers = dispatchers,
            storageNodeDao = storageNodeDao,
            mutationJournal = mutationJournal
        )
    }

    @Provides
    @Singleton
    fun provideMutationFinalizer(
        @ApplicationContext context: Context,
        storageQueryClient: StorageQueryClient,
        volumeProvider: VolumeProvider,
        folderStatsStore: FolderStatsStore,
        thumbnailCacheStore: ThumbnailCacheStore,
        storageNodeDao: StorageNodeDao,
        storageMutationNotifier: StorageMutationNotifier
    ): MutationFinalizer {
        return MutationFinalizer(context, storageQueryClient, volumeProvider, folderStatsStore, thumbnailCacheStore, storageNodeDao, storageMutationNotifier)
    }

    @Provides
    @Singleton
    fun provideStorageMutationFinalizer(finalizer: MutationFinalizer): StorageMutationFinalizer = finalizer

    @Provides
    @Singleton
    fun provideStorageMutationNotifier(
        notifier: DefaultStorageMutationNotifier
    ): StorageMutationNotifier = notifier

    @Provides
    @Singleton
    fun provideMutationJournal(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        dispatchers: ArcileDispatchers
    ): MutationJournal {
        return DefaultMutationJournal(context, volumeProvider, dispatchers)
    }

    @Provides
    @Singleton
    fun provideFolderStatsStore(
        @ApplicationContext context: Context,
        folderStatsDao: FolderStatsDao,
        storageWorkCoordinator: StorageWorkCoordinator,
        dispatchers: ArcileDispatchers
    ): FolderStatsStore {
        return DefaultFolderStatsStore(
            context,
            folderStatsDao = folderStatsDao,
            workerScope = CoroutineScope(SupervisorJob() + dispatchers.storage),
            storageWorkCoordinator = storageWorkCoordinator
        )
    }

    @Provides
    @Singleton
    fun provideStorageWorkCoordinator(
        coordinator: DefaultStorageWorkCoordinator
    ): StorageWorkCoordinator {
        return coordinator
    }

    @Provides
    @Singleton
    fun provideFileBrowserRepository(
        @ApplicationContext context: Context,
        fileSystemDataSource: FileSystemDataSource,
        folderStatsStore: FolderStatsStore,
        mutationFinalizer: MutationFinalizer,
        dispatchers: ArcileDispatchers
    ): FileBrowserRepository = DefaultFileBrowserRepository(
        fileSystemDataSource,
        folderStatsStore,
        dispatchers,
        MediaFolderReindexer(context, mutationFinalizer, dispatchers)
    )

    @Provides
    @Singleton
    fun provideFileMutationRepository(
        fileSystemDataSource: FileSystemDataSource,
        volumeRepository: VolumeRepository,
        trashRepository: TrashRepository,
        dispatchers: ArcileDispatchers,
        storageWorkCoordinator: StorageWorkCoordinator
    ): FileMutationRepository = DefaultFileMutationRepository(
        fileSystemDataSource,
        volumeRepository,
        trashRepository,
        dispatchers,
        storageWorkCoordinator
    )

    @Provides
    @Singleton
    fun provideStorageQueryRepository(
        volumeProvider: VolumeProvider,
        storageQueryClient: StorageQueryClient,
        trashManager: TrashManager,
        recentFilesSnapshotStore: RecentFilesSnapshotStore,
        dispatchers: ArcileDispatchers,
        rootStorageUsageProvider: RootStorageUsageProvider
    ): DefaultStorageQueryRepository = DefaultStorageQueryRepository(
        volumeProvider,
        storageQueryClient,
        trashManager,
        recentFilesSnapshotStore,
        dispatchers,
        rootStorageUsageProvider
    )

    @Provides
    @Singleton
    fun provideSearchRepository(repository: DefaultStorageQueryRepository): SearchRepository = repository

    @Provides
    @Singleton
    fun provideAudioLibraryRepository(
        @ApplicationContext context: Context,
        volumeProvider: VolumeProvider,
        dispatchers: ArcileDispatchers
    ): AudioLibraryRepository = DefaultAudioLibraryRepository(
        context = context,
        volumeProvider = volumeProvider,
        dispatchers = dispatchers
    )

    @Provides
    @Singleton
    fun provideStorageAnalyticsRepository(
        repository: DefaultStorageQueryRepository
    ): StorageAnalyticsRepository = repository

    @Provides
    @Singleton
    fun provideTrashRepository(
        trashManager: TrashManager,
        authorizationGateway: dev.qtremors.arcile.core.runtime.NativeStorageAuthorizationGateway
    ): TrashRepository = DefaultTrashRepository(trashManager, authorizationGateway)

    @Provides
    @Singleton
    fun provideArchiveRepository(archiveManager: ArchiveManager): ArchiveRepository =
        DefaultArchiveRepository(archiveManager)

    @Provides
    @Singleton
    fun provideVolumeRepository(
        volumeProvider: VolumeProvider,
        fileSystemDataSource: FileSystemDataSource,
        dispatchers: ArcileDispatchers
    ): VolumeRepository =
        DefaultVolumeRepository(volumeProvider, fileSystemDataSource, dispatchers)

    @Provides
    @Singleton
    fun provideClipboardRepository(
        fileSystemDataSource: FileSystemDataSource
    ): ClipboardRepository = DefaultClipboardRepository(fileSystemDataSource)

    @Provides
    @Singleton
    fun provideStorageUsageScanner(scanner: DefaultStorageUsageScanner): StorageUsageScanner = scanner

    @Provides
    @Singleton
    fun provideStorageCleanerScanner(scanner: DefaultStorageCleanerScanner): StorageCleanerScanner = scanner

    @Provides
    @Singleton
    fun provideImageCatalogRepository(repository: DefaultImageCatalogRepository): ImageCatalogRepository = repository
}
