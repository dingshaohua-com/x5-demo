package com.example.x5demo

import android.content.Context
import android.content.Intent
import android.util.Log
import com.tencent.smtt.export.external.TbsCoreSettings
import com.tencent.smtt.sdk.QbSdk
import com.tencent.smtt.sdk.TbsFramework
import com.tencent.smtt.sdk.core.dynamicinstall.DynamicInstallManager
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import com.tencent.smtt.sdk.ProgressListener;
import android.widget.ProgressBar;

class TbsHelper (
    private val applicationContext: Context,
    private val mainActivity: MainActivity,
    private val progressBar: ProgressBar
) {
    private val TAG = "MainActivity"


    private fun saveInputStreamToFile(inputStream: InputStream, filePath: String): File? {
        return try {
            // 1. 创建目标文件对象 - 在应用的内部存储目录中
            val file = File(applicationContext.filesDir, filePath)
            // 最终路径类似：/data/data/你的包名/files/config/config_47405.tbs

            // 2. 创建输出流准备写入
            val out = FileOutputStream(file)

            // 3. 创建缓冲区，提高复制效率
            val buffer = ByteArray(1024)  // 1KB 缓冲区
            var bytesRead: Int

            // 4. 循环读取输入流并写入输出流
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                out.write(buffer, 0, bytesRead)  // 将读取的数据写入文件
            }

            // 5. 关闭流，释放资源
            out.close()
            inputStream.close()

            // 6. 记录成功信息
            Log.e(TAG, "saveInputStreamToFile: ${file.path}")
            file  // 返回复制后的文件对象
        } catch (e: IOException) {
            Log.e(TAG, "出现异常: ${e.localizedMessage}")
            null  // 出错时返回 null
        }
    }

    private fun getConfigFile(): File? {
        return try {
            val inputStream = applicationContext.assets.open(TBSEnv.CONFIG_PATH)
            val inputFileName = TBSEnv.CONFIG_PATH.substringAfter("/")
            saveInputStreamToFile(inputStream, inputFileName)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    // 预初始化回调
    private val preInitCallback = object : QbSdk.PreInitCallback {
        override fun onCoreInitFinished() {
            Log.e(TAG, "onCoreInitFinished: 初始化成功")
            val intent = Intent(mainActivity, WebActivity::class.java)
            mainActivity.startActivity(intent)
            mainActivity.finish()
        }

        override fun onViewInitFinished(isX5Code: Boolean) {
            Log.e(TAG, "是否使用X5内核: $isX5Code")
        }
    }

    private fun downloadConfigTBS(configFile: File) {
        // 3. 设置TBS框架
        TbsFramework.setUp(applicationContext, configFile)

        // 4. 动态安装管理
        val manager = DynamicInstallManager(applicationContext)
        manager.registerListener(object : ProgressListener {
            override fun onProgress(progress: Int) {
                Log.i(TAG, "downloadConfigTBS: $progress")
                mainActivity.runOnUiThread {
                    progressBar.progress = progress
                }
            }

            override fun onFinished() {
                Log.i(TAG, "下载完成，开始预初始化")
                QbSdk.preInit(mainActivity, preInitCallback)
            }

            override fun onFailed(code: Int, msg: String) {
                Log.i(TAG, "onError: $code; msg: $msg")
            }
        })
        manager.startInstall()
    }


    fun initPublicTBS() {
        // 1. 初始化TBS设置
        val map = HashMap<String, Any>()
        map[TbsCoreSettings.MULTI_PROCESS_ENABLE] = 1
        QbSdk.initTbsSettings(map)

        // 2. 获取配置文件
        val configFile = getConfigFile()
        if (configFile != null && configFile.exists()) {
            Log.e(TAG, "拿到文件")
            Log.e(TAG, "文件路径: ${configFile.absolutePath}")
            downloadConfigTBS(configFile)
        } else {
            Log.e(TAG, "未拿到文件")
        }
    }
}