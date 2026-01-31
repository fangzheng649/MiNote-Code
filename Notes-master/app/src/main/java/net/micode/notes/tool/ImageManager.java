/*
 * Copyright (c) 2010-2011, The MiCode Open Source Community (www.micode.net)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *        http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.micode.notes.tool;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 图片管理类，负责图片的选择、压缩、编码和解码等操作
 * <p>
 * 核心职责：
 * <ul>
 *   <li>提供从图库选择图片的功能</li>
 *   <li>实现图片压缩算法，减少图片存储空间</li>
 *   <li>将图片转换为Base64编码，便于存储到数据库</li>
 *   <li>从Base64编码中解码图片</li>
 *   <li>管理图片的尺寸和格式</li>
 *   <li>处理图片方向，确保正确显示</li>
 * </ul>
 * <p>
 * 设计意图：
 * <ul>
 *   <li>封装图片相关的所有操作，提供统一的访问接口</li>
 *   <li>实现高效的图片压缩算法，平衡图片质量和存储大小</li>
 *   <li>支持多种图片格式和尺寸</li>
 *   <li>确保图片的正确显示方向</li>
 *   <li>提供线程安全的操作方式</li>
 * </ul>
 * <p>
 * 与其他类的关联：
 * <ul>
 *   <li>被NoteEditActivity使用，用于处理图片插入功能</li>
 *   <li>使用Notes.ImageNote中定义的字段映射</li>
 *   <li>与Content Provider交互，存储和读取图片数据</li>
 * </ul>
 */
public class ImageManager {
    private static final String TAG = "ImageManager";

    // 图片压缩质量，取值范围0-100
    private static final int COMPRESS_QUALITY = 80;
    
    // 图片最大宽度，超过此宽度将被压缩
    private static final int MAX_WIDTH = 1024;
    
    // 图片最大高度，超过此高度将被压缩
    private static final int MAX_HEIGHT = 1024;
    
    // 图片格式常量
    public static final String FORMAT_JPG = "jpg";
    public static final String FORMAT_PNG = "png";
    public static final String FORMAT_WEBP = "webp";
    
    // 单例实例
    private static ImageManager sInstance;
    
    // 上下文对象
    private Context mContext;
    
    /**
     * 私有构造方法，防止外部实例化
     * @param context 上下文对象
     */
    private ImageManager(Context context) {
        mContext = context.getApplicationContext();
    }
    
    /**
     * 获取单例实例
     * @param context 上下文对象
     * @return ImageManager实例
     */
    public static synchronized ImageManager getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new ImageManager(context);
        }
        return sInstance;
    }
    
    /**
     * 创建选择图片的Intent
     * @return 选择图片的Intent
     */
    public Intent createPickImageIntent() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        intent.setType("image/*");
        return intent;
    }
    
    /**
     * 从Uri获取图片路径
     * @param uri 图片Uri
     * @return 图片路径
     */
    public String getImagePathFromUri(Uri uri) {
        String[] projection = {MediaStore.Images.Media.DATA};
        Cursor cursor = mContext.getContentResolver().query(uri, projection, null, null, null);
        if (cursor != null) {
            try {
                int columnIndex = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA);
                cursor.moveToFirst();
                return cursor.getString(columnIndex);
            } catch (Exception e) {
                Log.e(TAG, "Error getting image path from Uri", e);
            } finally {
                cursor.close();
            }
        }
        return null;
    }
    
    /**
     * 压缩图片
     * @param bitmap 原始图片
     * @return 压缩后的图片
     */
    public Bitmap compressImage(Bitmap bitmap) {
        // 计算压缩比例
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        float scaleWidth = 1.0f;
        float scaleHeight = 1.0f;
        
        if (width > MAX_WIDTH) {
            scaleWidth = ((float) MAX_WIDTH) / width;
        }
        
        if (height > MAX_HEIGHT) {
            scaleHeight = ((float) MAX_HEIGHT) / height;
        }
        
        // 取最小的压缩比例
        float scale = Math.min(scaleWidth, scaleHeight);
        
        // 如果不需要压缩，直接返回原图
        if (scale >= 1.0f) {
            return bitmap;
        }
        
        // 计算新的尺寸
        int newWidth = (int) (width * scale);
        int newHeight = (int) (height * scale);
        
        // 创建缩放矩阵
        Matrix matrix = new Matrix();
        matrix.postScale(scale, scale);
        
        // 缩放图片
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }
    
    /**
     * 处理图片方向，确保正确显示
     * @param bitmap 原始图片
     * @param imagePath 图片路径
     * @return 方向正确的图片
     */
    public Bitmap fixImageOrientation(Bitmap bitmap, String imagePath) {
        try {
            ExifInterface exif = new ExifInterface(imagePath);
            int orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            
            Matrix matrix = new Matrix();
            switch (orientation) {
                case ExifInterface.ORIENTATION_ROTATE_90:
                    matrix.postRotate(90);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_180:
                    matrix.postRotate(180);
                    break;
                case ExifInterface.ORIENTATION_ROTATE_270:
                    matrix.postRotate(270);
                    break;
                case ExifInterface.ORIENTATION_FLIP_HORIZONTAL:
                    matrix.preScale(-1, 1);
                    break;
                case ExifInterface.ORIENTATION_FLIP_VERTICAL:
                    matrix.preScale(1, -1);
                    break;
                default:
                    return bitmap;
            }
            
            return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        } catch (IOException e) {
            Log.e(TAG, "Error fixing image orientation", e);
            return bitmap;
        }
    }
    
    /**
     * 将Bitmap转换为Base64编码
     * @param bitmap 图片Bitmap
     * @param format 图片格式
     * @return Base64编码的图片数据
     */
    public String bitmapToBase64(Bitmap bitmap, String format) {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        // 根据格式选择压缩格式
        Bitmap.CompressFormat compressFormat;
        switch (format.toLowerCase()) {
            case FORMAT_PNG:
                compressFormat = Bitmap.CompressFormat.PNG;
                break;
            case FORMAT_WEBP:
                compressFormat = Bitmap.CompressFormat.WEBP;
                break;
            case FORMAT_JPG:
            default:
                compressFormat = Bitmap.CompressFormat.JPEG;
                break;
        }
        
        // 压缩图片并转换为字节数组
        boolean isCompressed = bitmap.compress(compressFormat, COMPRESS_QUALITY, outputStream);
        if (!isCompressed) {
            Log.e(TAG, "Failed to compress bitmap");
            try {
                outputStream.close();
            } catch (IOException e) {
                Log.e(TAG, "Error closing output stream", e);
            }
            return null;
        }
        
        byte[] imageBytes = outputStream.toByteArray();
        
        // 关闭输出流
        try {
            outputStream.close();
        } catch (IOException e) {
            Log.e(TAG, "Error closing output stream", e);
        }
        
        // 转换为Base64编码 - 使用NO_WRAP标志，确保不添加换行符
        return Base64.encodeToString(imageBytes, Base64.NO_WRAP);
    }
    
    /**
     * 从Base64编码中解码图片
     * @param base64String Base64编码的图片数据
     * @return 图片Bitmap
     */
    public Bitmap base64ToBitmap(String base64String) {
        try {
            if (base64String == null || base64String.isEmpty()) {
                Log.e(TAG, "Base64 string is null or empty");
                return null;
            }
            
            Log.d(TAG, "Base64 string length: " + base64String.length());
            Log.d(TAG, "Base64 string preview: " + base64String.substring(0, Math.min(100, base64String.length())) + "...");
            
            // 移除可能的前缀（如果有）
            String cleanBase64 = base64String;
            if (cleanBase64.startsWith("data:image/")) {
                int commaIndex = cleanBase64.indexOf(",");
                if (commaIndex != -1) {
                    cleanBase64 = cleanBase64.substring(commaIndex + 1);
                    Log.d(TAG, "Removed prefix, new length: " + cleanBase64.length());
                }
            }
            
            // 移除可能的换行符和空格
            cleanBase64 = cleanBase64.replaceAll("\\s+", "");
            Log.d(TAG, "Cleaned base64 length: " + cleanBase64.length());
            
            // 解码Base64字符串 - 尝试多种Base64标志组合
            byte[] imageBytes = null;
            int[] decodeFlags = {Base64.NO_WRAP, Base64.DEFAULT, Base64.NO_PADDING, Base64.URL_SAFE};
            String[] flagNames = {"NO_WRAP", "DEFAULT", "NO_PADDING", "URL_SAFE"};
            
            for (int i = 0; i < decodeFlags.length; i++) {
                try {
                    imageBytes = Base64.decode(cleanBase64, decodeFlags[i]);
                    Log.d(TAG, "Successfully decoded with " + flagNames[i] + " flag, bytes length: " + imageBytes.length);
                    break;
                } catch (Exception e) {
                    Log.d(TAG, "Failed with " + flagNames[i] + " flag: " + e.getMessage());
                }
            }
            
            // 检查解码结果
            if (imageBytes == null || imageBytes.length == 0) {
                Log.e(TAG, "Decoded byte array is null or empty");
                return null;
            }
            
            // 解码为Bitmap
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = false;
            
            // 尝试多种配置选项
            Bitmap.Config[] configs = {Bitmap.Config.RGB_565, Bitmap.Config.ARGB_8888, Bitmap.Config.ARGB_4444};
            String[] configNames = {"RGB_565", "ARGB_8888", "ARGB_4444"};
            
            Bitmap bitmap = null;
            for (int i = 0; i < configs.length; i++) {
                options.inPreferredConfig = configs[i];
                try {
                    bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length, options);
                    if (bitmap != null) {
                        Log.d(TAG, "Successfully decoded bitmap with " + configNames[i] + " config, size: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                        break;
                    } else {
                        Log.d(TAG, "Failed to decode bitmap with " + configNames[i] + " config");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error decoding with " + configNames[i] + " config: " + e.getMessage());
                }
            }
            
            // 最后尝试使用默认选项
            if (bitmap == null) {
                try {
                    bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.length);
                    if (bitmap != null) {
                        Log.d(TAG, "Successfully decoded bitmap with default options, size: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                    } else {
                        Log.e(TAG, "Failed to decode bitmap with default options");
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Error with default decoding: " + e.getMessage());
                }
            }
            
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Error decoding base64 image: " + e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * 从Uri加载图片
     * @param uri 图片Uri
     * @return 图片Bitmap
     */
    public Bitmap loadImageFromUri(Uri uri) {
        try {
            Log.d(TAG, "Loading image from Uri: " + uri.toString());
            
            // 直接从Uri加载图片
            Bitmap bitmap = BitmapFactory.decodeStream(
                    mContext.getContentResolver().openInputStream(uri));
            
            if (bitmap != null) {
                Log.d(TAG, "Successfully loaded bitmap from Uri, original size: " + bitmap.getWidth() + "x" + bitmap.getHeight());
                
                // 压缩图片
                Bitmap compressedBitmap = compressImage(bitmap);
                
                // 如果压缩后的图片与原图不同，释放原图资源
                if (compressedBitmap != bitmap) {
                    bitmap.recycle();
                }
                
                return compressedBitmap;
            } else {
                Log.e(TAG, "Failed to decode bitmap from Uri");
                return null;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading image from Uri: " + e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * 从文件路径加载图片
     * @param imagePath 图片路径
     * @return 图片Bitmap
     */
    public Bitmap loadImageFromPath(String imagePath) {
        try {
            // 计算图片尺寸，避免内存溢出
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(imagePath, options);
            
            // 计算缩放比例
            int scale = calculateInSampleSize(options, MAX_WIDTH, MAX_HEIGHT);
            
            // 加载缩放后的图片
            options.inJustDecodeBounds = false;
            options.inSampleSize = scale;
            options.inPreferredConfig = Bitmap.Config.RGB_565; // 使用RGB_565减少内存占用
            
            Bitmap bitmap = BitmapFactory.decodeFile(imagePath, options);
            
            // 处理图片方向
            bitmap = fixImageOrientation(bitmap, imagePath);
            
            // 进一步压缩图片
            bitmap = compressImage(bitmap);
            
            return bitmap;
        } catch (Exception e) {
            Log.e(TAG, "Error loading image from path", e);
            return null;
        }
    }
    
    /**
     * 计算图片缩放比例
     * @param options 图片选项
     * @param reqWidth 请求宽度
     * @param reqHeight 请求高度
     * @return 缩放比例
     */
    private int calculateInSampleSize(BitmapFactory.Options options, int reqWidth, int reqHeight) {
        // 原始图片尺寸
        final int height = options.outHeight;
        final int width = options.outWidth;
        int inSampleSize = 1;
        
        if (height > reqHeight || width > reqWidth) {
            final int halfHeight = height / 2;
            final int halfWidth = width / 2;
            
            // 计算最大的inSampleSize值，该值为2的幂次方，且确保缩放后的图片尺寸大于等于请求尺寸
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2;
            }
        }
        
        return inSampleSize;
    }
    
    /**
     * 获取图片格式
     * @param imagePath 图片路径
     * @return 图片格式
     */
    public String getImageFormat(String imagePath) {
        if (imagePath == null) {
            return FORMAT_JPG;
        }
        
        String extension = imagePath.substring(imagePath.lastIndexOf('.') + 1).toLowerCase();
        switch (extension) {
            case "png":
                return FORMAT_PNG;
            case "webp":
                return FORMAT_WEBP;
            case "jpg":
            case "jpeg":
            default:
                return FORMAT_JPG;
        }
    }
    
    /**
     * 生成唯一的图片文件名
     * @param format 图片格式
     * @return 唯一的图片文件名
     */
    public String generateUniqueFileName(String format) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        return "IMG_" + sdf.format(new Date()) + "." + format;
    }
}
