package com.example.hotelmanagement.utils;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.GlideBuilder;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.engine.cache.LruResourceCache;
import com.bumptech.glide.load.engine.cache.MemorySizeCalculator;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.module.AppGlideModule;
import com.bumptech.glide.request.RequestOptions;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;

/**
 * Custom Glide module to optimize image loading for the app
 */
@GlideModule
public class HotelGlideModule extends AppGlideModule {
    private static final String TAG = "HotelGlideModule";
    
    @Override
    public void applyOptions(@NonNull Context context, @NonNull GlideBuilder builder) {
        // Set log level to show important messages
        builder.setLogLevel(Log.INFO);
        
        // Increase memory cache size
        MemorySizeCalculator calculator = new MemorySizeCalculator.Builder(context)
                .setMemoryCacheScreens(3) // Default is 2
                .build();
        builder.setMemoryCache(new LruResourceCache(calculator.getMemoryCacheSize()));
        
        // Set default request options
        RequestOptions requestOptions = new RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.ALL) // Cache both original and resized images
                .skipMemoryCache(false) // Use memory cache
                .timeout(15000); // 15 second timeout (longer than default)
                
        builder.setDefaultRequestOptions(requestOptions);
    }
    
    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide, @NonNull Registry registry) {
        // Create a custom OkHttp client with increased timeouts
        OkHttpClient.Builder clientBuilder = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS);
                
        // Register the custom client for loading images
        registry.replace(GlideUrl.class, InputStream.class, 
                new OkHttpUrlLoader.Factory(clientBuilder.build()));
        
        Log.d(TAG, "Registered custom OkHttp client for Glide with extended timeouts");
    }
    
    // Don't parse Glide manifest, we're providing modules programmatically
    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }
} 