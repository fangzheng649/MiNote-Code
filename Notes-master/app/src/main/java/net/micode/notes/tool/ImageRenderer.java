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
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * 图片渲染类，负责将图片渲染到UI界面上
 * <p>
 * 核心职责：
 * <ul>
 *   <li>将Base64编码的图片数据渲染到ImageView组件</li>
 *   <li>支持图片的居中显示和单独成行</li>
 *   <li>实现图片的缩放和调整大小</li>
 *   <li>处理图片的加载和显示状态</li>
 *   <li>提供线程安全的图片渲染方式</li>
 *   <li>支持多种图片显示效果</li>
 * </ul>
 * <p>
 * 设计意图：
 * <ul>
 *   <li>封装图片渲染的所有操作，提供统一的访问接口</li>
 *   <li>实现高效的图片渲染算法，确保流畅的UI体验</li>
 *   <li>支持图片的各种显示效果和布局方式</li>
 *   <li>提供线程安全的操作方式</li>
 *   <li>优化内存使用，避免内存泄漏</li>
 * </ul>
 * <p>
 * 与其他类的关联：
 * <ul>
 *   <li>被NoteEditActivity使用，用于在编辑界面中显示图片</li>
 *   <li>与ImageManager配合使用，实现图片的解码和渲染</li>
 *   <li>与NoteEditText交互，实现图片和文本的混合排版</li>
 * </ul>
 */
public class ImageRenderer {
    private static final String TAG = "ImageRenderer";
    
    // 单例实例
    private static ImageRenderer sInstance;
    
    // 图片管理器实例，用于图片解码
    private ImageManager mImageManager;
    
    /**
     * 私有构造方法，防止外部实例化
     * @param context 上下文对象
     */
    private ImageRenderer(Context context) {
        mImageManager = ImageManager.getInstance(context);
    }
    
    /**
     * 获取单例实例
     * @param context 上下文对象
     * @return ImageRenderer实例
     */
    public static synchronized ImageRenderer getInstance(Context context) {
        if (sInstance == null) {
            sInstance = new ImageRenderer(context);
        }
        return sInstance;
    }
    
    /**
     * 创建用于显示图片的ImageView组件
     * @param context 上下文对象
     * @param bitmap 图片Bitmap
     * @return ImageView组件
     */
    public ImageView createImageView(Context context, Bitmap bitmap) {
        ImageView imageView = new ImageView(context);
        
        // 设置图片缩放类型
        imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        
        // 设置图片
        imageView.setImageBitmap(bitmap);
        
        // 设置布局参数
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        
        // 设置居中显示和外边距
        layoutParams.gravity = Gravity.CENTER;
        layoutParams.setMargins(0, 16, 0, 16);
        
        imageView.setLayoutParams(layoutParams);
        
        return imageView;
    }
    
    /**
     * 创建用于显示Base64编码图片的ImageView组件
     * @param context 上下文对象
     * @param base64String Base64编码的图片数据
     * @return ImageView组件
     */
    public ImageView createImageViewFromBase64(Context context, String base64String) {
        // 从Base64编码中解码图片
        Bitmap bitmap = mImageManager.base64ToBitmap(base64String);
        
        if (bitmap == null) {
            Log.e(TAG, "Failed to decode base64 image");
            return null;
        }
        
        return createImageView(context, bitmap);
    }
    
    /**
     * 将图片添加到容器中，实现单独成行和居中显示
     * @param container 容器组件
     * @param bitmap 图片Bitmap
     */
    public void addImageToContainer(ViewGroup container, Bitmap bitmap) {
        ImageView imageView = createImageView(container.getContext(), bitmap);
        container.addView(imageView);
    }
    
    /**
     * 将Base64编码的图片添加到容器中
     * @param container 容器组件
     * @param base64String Base64编码的图片数据
     */
    public void addImageToContainerFromBase64(ViewGroup container, String base64String) {
        ImageView imageView = createImageViewFromBase64(container.getContext(), base64String);
        if (imageView != null) {
            container.addView(imageView);
        }
    }
    
    /**
     * 调整图片大小，使其适应容器宽度
     * @param bitmap 原始图片
     * @param containerWidth 容器宽度
     * @return 调整大小后的图片
     */
    public Bitmap resizeImageToFitContainer(Bitmap bitmap, int containerWidth) {
        if (bitmap == null || containerWidth <= 0) {
            return bitmap;
        }
        
        // 计算缩放比例
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        
        // 如果图片宽度小于容器宽度，直接返回原图
        if (width <= containerWidth) {
            return bitmap;
        }
        
        // 计算新的高度，保持原比例
        float scale = (float) containerWidth / width;
        int newHeight = (int) (height * scale);
        
        // 调整图片大小
        return Bitmap.createScaledBitmap(bitmap, containerWidth, newHeight, true);
    }
    
    /**
     * 将图片绘制到Canvas上，实现居中显示
     * @param canvas Canvas对象
     * @param bitmap 图片Bitmap
     * @param canvasWidth Canvas宽度
     * @param canvasHeight Canvas高度
     */
    public void drawImageCentered(Canvas canvas, Bitmap bitmap, int canvasWidth, int canvasHeight) {
        if (bitmap == null || canvas == null) {
            return;
        }
        
        // 计算绘制位置，实现居中显示
        int left = (canvasWidth - bitmap.getWidth()) / 2;
        int top = (canvasHeight - bitmap.getHeight()) / 2;
        
        // 绘制图片
        Paint paint = new Paint();
        canvas.drawBitmap(bitmap, left, top, paint);
    }
    
    /**
     * 将Drawable对象转换为Bitmap
     * @param drawable Drawable对象
     * @return Bitmap对象
     */
    public Bitmap drawableToBitmap(Drawable drawable) {
        if (drawable == null) {
            return null;
        }
        
        if (drawable instanceof BitmapDrawable) {
            return ((BitmapDrawable) drawable).getBitmap();
        }
        
        // 创建新的Bitmap并绘制Drawable
        int width = drawable.getIntrinsicWidth();
        int height = drawable.getIntrinsicHeight();
        
        if (width <= 0 || height <= 0) {
            return null;
        }
        
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        drawable.setBounds(0, 0, width, height);
        drawable.draw(canvas);
        
        return bitmap;
    }
    
    /**
     * 缩放图片，保持原比例
     * @param bitmap 原始图片
     * @param maxWidth 最大宽度
     * @param maxHeight 最大高度
     * @return 缩放后的图片
     */
    public Bitmap scaleImage(Bitmap bitmap, int maxWidth, int maxHeight) {
        if (bitmap == null) {
            return null;
        }
        
        // 计算缩放比例
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        
        // 如果图片尺寸已经在范围内，直接返回原图
        if (width <= maxWidth && height <= maxHeight) {
            return bitmap;
        }
        
        // 计算缩放比例，取最小的比例
        float scaleWidth = (float) maxWidth / width;
        float scaleHeight = (float) maxHeight / height;
        float scale = Math.min(scaleWidth, scaleHeight);
        
        // 计算新的尺寸
        int newWidth = (int) (width * scale);
        int newHeight = (int) (height * scale);
        
        // 缩放图片
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
    }
    
    /**
     * 回收图片资源，释放内存
     * @param bitmap 图片Bitmap
     */
    public void recycleBitmap(Bitmap bitmap) {
        if (bitmap != null && !bitmap.isRecycled()) {
            bitmap.recycle();
        }
    }
    
    /**
     * 回收ImageView中的图片资源
     * @param imageView ImageView组件
     */
    public void recycleImageView(ImageView imageView) {
        if (imageView != null) {
            Drawable drawable = imageView.getDrawable();
            if (drawable instanceof BitmapDrawable) {
                Bitmap bitmap = ((BitmapDrawable) drawable).getBitmap();
                recycleBitmap(bitmap);
            }
            imageView.setImageDrawable(null);
        }
    }
    
    /**
     * 创建包含图片的LinearLayout，实现图片单独成行
     * @param context 上下文对象
     * @param bitmap 图片Bitmap
     * @return LinearLayout组件
     */
    public LinearLayout createImageRow(Context context, Bitmap bitmap) {
        LinearLayout linearLayout = new LinearLayout(context);
        
        // 设置布局参数，填充父容器
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        linearLayout.setLayoutParams(layoutParams);
        
        // 设置居中显示
        linearLayout.setGravity(Gravity.CENTER);
        
        // 添加图片视图
        ImageView imageView = createImageView(context, bitmap);
        linearLayout.addView(imageView);
        
        return linearLayout;
    }
    
    /**
     * 创建包含Base64编码图片的LinearLayout
     * @param context 上下文对象
     * @param base64String Base64编码的图片数据
     * @return LinearLayout组件
     */
    public LinearLayout createImageRowFromBase64(Context context, String base64String) {
        ImageView imageView = createImageViewFromBase64(context, base64String);
        if (imageView == null) {
            return null;
        }
        
        LinearLayout linearLayout = new LinearLayout(context);
        
        // 设置布局参数，填充父容器
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        linearLayout.setLayoutParams(layoutParams);
        
        // 设置居中显示
        linearLayout.setGravity(Gravity.CENTER);
        
        // 添加图片视图
        linearLayout.addView(imageView);
        
        return linearLayout;
    }
    
    /**
     * 更新ImageView中的图片，优化内存使用
     * @param imageView ImageView组件
     * @param bitmap 新的图片Bitmap
     */
    public void updateImageView(ImageView imageView, Bitmap bitmap) {
        if (imageView == null) {
            return;
        }
        
        // 回收旧的图片资源
        Drawable oldDrawable = imageView.getDrawable();
        if (oldDrawable instanceof BitmapDrawable) {
            Bitmap oldBitmap = ((BitmapDrawable) oldDrawable).getBitmap();
            if (oldBitmap != null && !oldBitmap.isRecycled()) {
                oldBitmap.recycle();
            }
        }
        
        // 设置新的图片
        imageView.setImageBitmap(bitmap);
    }
    
    /**
     * 获取合适的图片显示尺寸，考虑屏幕宽度和图片原始尺寸
     * @param originalWidth 图片原始宽度
     * @param originalHeight 图片原始高度
     * @param containerWidth 容器宽度
     * @return 合适的图片尺寸，包含width和height
     */
    public int[] getOptimalImageSize(int originalWidth, int originalHeight, int containerWidth) {
        if (originalWidth <= 0 || originalHeight <= 0 || containerWidth <= 0) {
            return new int[]{originalWidth, originalHeight};
        }
        
        // 计算缩放比例
        float scale = 1.0f;
        if (originalWidth > containerWidth) {
            scale = (float) containerWidth / originalWidth;
        }
        
        // 计算新的尺寸
        int newWidth = (int) (originalWidth * scale);
        int newHeight = (int) (originalHeight * scale);
        
        return new int[]{newWidth, newHeight};
    }
}
