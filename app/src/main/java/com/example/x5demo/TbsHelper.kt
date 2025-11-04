package com.example.x5demo

import android.content.Context
import android.util.Log
import android.view.LayoutInflater
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import com.example.x5demo.TBSEnv.CONFIG_PATH
import com.tencent.smtt.export.external.TbsCoreSettings
import com.tencent.smtt.sdk.QbSdk
import com.tencent.smtt.sdk.TbsFramework
import com.tencent.smtt.sdk.core.dynamicinstall.DynamicInstallManager
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import com.tencent.smtt.sdk.ProgressListener

class TbsHelper (
    private val applicationContext: Context,
    private val mainActivity: MainActivity,
    private val onInitSuccess: () -> Unit  // 初始化成功的回调
) {
    private val TAG = "MainActivity"
    private var progressDialog: AlertDialog? = null
    private var progressBar: ProgressBar? = null
    private var progressText: TextView? = null

    companion object {
        private const val PREF_NAME = "tbs_config"
        private const val KEY_FIRST_INSTALL = "first_install_done"
    }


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
            val inputStream = applicationContext.assets.open(CONFIG_PATH)
            val inputFileName = CONFIG_PATH.substringAfter("/")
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
            mainActivity.runOnUiThread {
                progressDialog?.dismiss()
            }
        }

        override fun onViewInitFinished(isX5Code: Boolean) {
            Log.e(TAG, "是否使用X5内核: $isX5Code")
            mainActivity.runOnUiThread {
                val kernelType = if (isX5Code) "X5内核" else "系统WebView内核"
                val message = "初始化完成\n使用: $kernelType"
                Toast.makeText(applicationContext, message, Toast.LENGTH_LONG).show()

                // 调用初始化成功的回调
                onInitSuccess()
            }
        }
    }

    fun initPublicTBS() {
        // 1. 初始化TBS设置
        val map = HashMap<String, Any>()
        map[TbsCoreSettings.MULTI_PROCESS_ENABLE] = 1
        QbSdk.initTbsSettings(map)

        // 2. 获取配置文件
        val configFile = getConfigFile()

        // 3. 设置TBS框架
        TbsFramework.setUp(applicationContext, configFile)

        // 显示进度对话框
        mainActivity.runOnUiThread {
            val dialogView = LayoutInflater.from(mainActivity).inflate(R.layout.dialog_progress, null)
            progressBar = dialogView.findViewById(R.id.progress_bar)
            progressText = dialogView.findViewById(R.id.progress_percent)

            progressDialog = AlertDialog.Builder(mainActivity)
                .setView(dialogView)
                .setCancelable(false)
                .create()

            progressDialog?.show()
        }

        // 4. 动态安装管理
        val manager = DynamicInstallManager(applicationContext)
        manager.registerListener(object : ProgressListener {
            override fun onProgress(progress: Int) {
                Log.i(TAG, "downloadConfigTBS: $progress")
                mainActivity.runOnUiThread {
                    progressBar?.progress = progress
                    progressText?.text = "$progress%"
                }
            }

            override fun onFinished() {
                Log.i(TAG, "下载完成，开始预初始化")
                mainActivity.runOnUiThread {
                    val messageText = progressDialog?.findViewById<TextView>(R.id.progress_message)
                    messageText?.text = "初始化中..."
                    progressBar?.isIndeterminate = true
                }
                QbSdk.preInit(mainActivity, preInitCallback)
            }

            override fun onFailed(code: Int, msg: String) {
                Log.e(TAG, "onError: $code; msg: $msg")
            }
        })
        manager.startInstall()
    }

}