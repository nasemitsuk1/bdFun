package com.aritxonly.bdfun.infra.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.aritxonly.bdfun.core.domain.PlaybackAlternates
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** 缓存以下切换线路，保留原缓存键和当前 Range。成功后同一播放会话后续分段直接用备用线路。 */
@OptIn(UnstableApi::class)
internal class AlternateDataSource(
    private val upstream: DataSource,
    private val switched: MutableMap<String, Uri>,
) : DataSource by upstream {
    private var retry: DataSpec? = null
    private var origin = ""
    private var readBytes = 0L

    override fun open(dataSpec: DataSpec): Long {
        retry = null
        readBytes = 0L
        val key = dataSpec.uri.toString()
        val backup = PlaybackAlternates.lookup(key) ?: return upstream.open(dataSpec)
        val previous = switched[key]
        return try {
            upstream.open(if (previous == null) dataSpec else dataSpec.withUri(previous)).also {
                origin = key
                retry = if (previous == null) dataSpec.withUri(Uri.parse(backup)) else dataSpec
            }
        } catch (error: HttpDataSource.HttpDataSourceException) {
            if (Thread.currentThread().isInterrupted || error.type != HttpDataSource.HttpDataSourceException.TYPE_OPEN) throw error
            try {
                upstream.close()
            } catch (close: IOException) {
                error.addSuppressed(close)
            }
            if (previous != null) {
                switched.remove(key)
                return upstream.open(dataSpec)
            }
            val uri = Uri.parse(backup)
            upstream.open(dataSpec.withUri(uri)).also { switched[key] = uri }
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        val alternate = retry
        val failure = try {
            val count = upstream.read(buffer, offset, length)
            if (count > 0) readBytes += count
            // 部分 CDN 会提前正常断开。仅在已知 Range 尚未读满时换线，未知长度的 EOF 保持原义。
            if (count != androidx.media3.common.C.RESULT_END_OF_INPUT || alternate == null ||
                alternate.length <= readBytes || Thread.currentThread().isInterrupted) return count
            java.io.EOFException("播放分片未读完")
        } catch (error: HttpDataSource.HttpDataSourceException) {
            if (alternate == null || error.type != HttpDataSource.HttpDataSourceException.TYPE_READ ||
                Thread.currentThread().isInterrupted ||
                (alternate.length >= 0 && readBytes >= alternate.length)) throw error
            error
        }
        // 每次打开最多切换一次。缓存以上保持原请求，备用线路只读未交付的 Range。
        retry = null
        return try {
            upstream.close()
            upstream.open(alternate.subrange(readBytes))
            val count = upstream.read(buffer, offset, length)
            if (alternate.uri.toString() == origin) switched.remove(origin)
            else switched[origin] = alternate.uri
            count
        } catch (error: IOException) {
            if (failure !== error) error.addSuppressed(failure)
            throw error
        }
    }

    class Factory(private val source: DataSource.Factory) : DataSource.Factory {
        private val switched = ConcurrentHashMap<String, Uri>()
        override fun createDataSource() = AlternateDataSource(source.createDataSource(), switched)
    }
}
