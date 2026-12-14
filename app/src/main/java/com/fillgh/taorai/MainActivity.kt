package com.fillgh.taorai

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.*
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.activity.ComponentActivity
import androidx.camera.core.*
import androidx.camera.core.Camera
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors
import kotlin.math.*

class MainActivity : ComponentActivity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var area: FrameLayout
    private lateinit var square: FrameLayout
    private lateinit var preview: PreviewView
    private lateinit var resultView: ResultView
    private lateinit var status: TextView
    private lateinit var hint: TextView
    private lateinit var score: TextView
    private lateinit var torchButton: Button
    private lateinit var captureButton: Button
    private var provider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var capture: ImageCapture? = null
    private var active = false
    private var busy = false
    private var result = false
    private var binding = false
    private var epoch = 0L
    private var boundSize = 0
    private val green = Color.rgb(32,61,53)
    private val paper = Color.rgb(243,241,235)
    private fun dp(n: Int) = (n * resources.displayMetrics.density).roundToInt()
    private fun label(s: String, sp: Float, color: Int = green) = TextView(this).apply {
        text = s; textSize = sp; setTextColor(color); gravity = Gravity.CENTER
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(paper)
            isSaveEnabled = false
            gravity = Gravity.CENTER_HORIZONTAL
        }
        root.setOnApplyWindowInsetsListener { v, ins ->
            val s = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(s.left+dp(12),s.top+dp(8),s.right+dp(12),s.bottom+dp(8))
            ins
        }
        val title = label("TaoRai · PILOT", 21f)
        title.setTypeface(null, Typeface.BOLD)
        root.addView(title, LinearLayout.LayoutParams(-1,dp(38)))
        status = label("จัดสันกระจกให้อยู่ครบในกรอบ", 18f)
        root.addView(status, LinearLayout.LayoutParams(-1,-2))
        score = label("", 14f)
        root.addView(score, LinearLayout.LayoutParams(-1,-2))
        area = FrameLayout(this)
        root.addView(area, LinearLayout.LayoutParams(-1,0,1f))
        square = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        area.addView(square, FrameLayout.LayoutParams(1,1,Gravity.CENTER))
        preview = PreviewView(this).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
        resultView = ResultView().apply { visibility = View.GONE; isSaveEnabled = false }
        square.addView(preview, FrameLayout.LayoutParams(-1,-1))
        square.addView(resultView, FrameLayout.LayoutParams(-1,-1))
        hint = label("ถ่ายจากตำแหน่งปลอดภัย · ให้เห็นครบทุกแผ่น",14f)
        root.addView(hint, LinearLayout.LayoutParams(-1,-2))
        val controls = LinearLayout(this).apply { orientation=LinearLayout.HORIZONTAL; gravity=Gravity.CENTER }
        torchButton = Button(this).apply { text="ไฟ OFF"; isEnabled=false; setOnClickListener { toggleTorch() } }
        captureButton = Button(this).apply {
            text="ถ่ายภาพ"; isEnabled=false
            setOnClickListener { if (result) resetToCamera() else takePhoto() }
        }
        controls.addView(torchButton, LinearLayout.LayoutParams(0,dp(56),1f))
        controls.addView(captureButton, LinearLayout.LayoutParams(0,dp(56),2f))
        root.addView(controls, LinearLayout.LayoutParams(-1,-2))
        setContentView(root)
        root.requestApplyInsets()
        area.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ ->
            val side = min(area.width,area.height)
            if (side > 0 && square.layoutParams.width != side) {
                square.layoutParams = FrameLayout.LayoutParams(side,side,Gravity.CENTER)
            }
        }
        preview.addOnLayoutChangeListener { _,_,_,_,_,_,_,_,_ ->
            if (active && !busy && !result && preview.width > 0 && preview.width != boundSize) bind()
        }
        if (!hasPermission()) requestPermissions(arrayOf(Manifest.permission.CAMERA),7)
    }
    private fun hasPermission() = checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED
    override fun onStart() {
        super.onStart()
        active=true
        preview.post { if (active) bind() }
    }
    override fun onStop() {
        active=false; epoch++; busy=false; result=false; binding=false
        camera?.cameraControl?.enableTorch(false)
        provider?.unbindAll()
        camera=null; capture=null; boundSize=0
        resultView.clear()
        resultView.visibility=View.GONE; preview.visibility=View.VISIBLE
        captureButton.text="ถ่ายภาพ"; captureButton.isEnabled=false
        torchButton.visibility=View.VISIBLE; torchButton.text="ไฟ OFF"; torchButton.isEnabled=false
        score.text=""; status.text="จัดสันกระจกให้อยู่ครบในกรอบ"
        hint.text="ถ่ายจากตำแหน่งปลอดภัย · ให้เห็นครบทุกแผ่น"
        super.onStop()
    }
    override fun onDestroy() {
        // Let pending capture callbacks close their ImageProxy even if activity is destroyed.
        worker.shutdown()
        resultView.clear()
        super.onDestroy()
    }
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode,permissions,grantResults)
        if (requestCode==7) {
            if (hasPermission()) preview.post { bind() }
            else status.text="ต้องอนุญาตกล้องใน Settings เพื่อใช้งาน"
        }
    }
    private fun bind() {
        if (!active || busy || result || binding || !hasPermission() || preview.width<=1) return
        if (resources.configuration.orientation != Configuration.ORIENTATION_PORTRAIT) {
            status.text="กรุณาใช้มือถือแนวตั้ง"; return
        }
        if (capture!=null && boundSize==preview.width) return
        val viewPort = preview.viewPort ?: return
        binding=true
        val token=epoch
        val future=ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (!active || token!=epoch || result) return@addListener
            binding=false
            try {
                val p=future.get()
                provider=p; p.unbindAll()
                val rotation=preview.display?.rotation ?: Surface.ROTATION_0
                val pv=Preview.Builder().setTargetRotation(rotation).build().also {
                    it.setSurfaceProvider(preview.surfaceProvider)
                }
                val ic=ImageCapture.Builder().setTargetRotation(rotation)
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setFlashMode(ImageCapture.FLASH_MODE_OFF).build()
                val group=UseCaseGroup.Builder().setViewPort(viewPort).addUseCase(pv).addUseCase(ic).build()
                val cam=p.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,group)
                camera=cam; capture=ic; boundSize=preview.width
                captureButton.isEnabled=true
                torchButton.isEnabled=cam.cameraInfo.hasFlashUnit()
                cam.cameraInfo.torchState.observe(this) { state ->
                    if (camera===cam) torchButton.text=if(state==TorchState.ON) "ไฟ ON" else "ไฟ OFF"
                }
                status.text="จัดสันกระจกให้อยู่ครบในกรอบ"
            } catch (_: Exception) {
                capture=null; camera=null; boundSize=0
                status.text="เปิดกล้องไม่ได้ · เปิดแอปใหม่"
                captureButton.isEnabled=false; torchButton.isEnabled=false
            }
        },ContextCompat.getMainExecutor(this))
    }
    private fun toggleTorch() {
        val cam=camera ?: return
        if (!busy && !result && cam.cameraInfo.hasFlashUnit())
            cam.cameraControl.enableTorch(cam.cameraInfo.torchState.value!=TorchState.ON)
    }
    private fun takePhoto() {
        val ic=capture ?: return
        if (!active || busy || result) return
        busy=true; captureButton.isEnabled=false; torchButton.isEnabled=false
        status.text="กำลังวิเคราะห์…"
        val token=++epoch
        // Main executor receives callback to ensure ImageProxy can always be closed.
        ic.takePicture(ContextCompat.getMainExecutor(this),object: ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                if (!active || token!=epoch) { image.close(); return }
                try {
                    worker.execute {
                        var bitmap: Bitmap?=null
                        var estimate: CountingEngine.Result?=null
                        try {
                            bitmap=decodeSquare(image)
                            if (bitmap!=null) {
                                val n=bitmap.width
                                val pixels=IntArray(n*n)
                                bitmap.getPixels(pixels,0,n,0,0,n,n)
                                estimate=CountingEngine.analyze(n,pixels)
                            }
                        } catch (_: Exception) { bitmap?.recycle(); bitmap=null }
                        catch (_: OutOfMemoryError) { bitmap?.recycle(); bitmap=null }
                        finally { image.close() }
                        val b=bitmap; val e=estimate
                        runOnUiThread {
                            if (!active || token!=epoch) b?.recycle()
                            else showResult(b,e)
                        }
                    }
                } catch (_: java.util.concurrent.RejectedExecutionException) {
                    image.close()
                    if (active && token==epoch) showResult(null,null)
                }
            }
            override fun onError(exception: ImageCaptureException) {
                if (active && token==epoch) showResult(null,null)
            }
        })
    }
    private fun decodeSquare(image: ImageProxy): Bitmap? {
        // Default ImageCapture output is JPEG; no file/output options or persistence.
        if (image.format != android.graphics.ImageFormat.JPEG) return null
        val buffer=image.planes[0].buffer
        val bytes=ByteArray(buffer.remaining()); buffer.get(bytes)
        val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
        if (bounds.outWidth != image.width || bounds.outHeight != image.height) return null
        val rect=image.cropRect
        if (rect.width()<=0 || rect.height()<=0 || abs(rect.width()-rect.height())>2) return null
        val decoder=BitmapRegionDecoder.newInstance(bytes,0,bytes.size,false) ?: return null
        val decoded=try { decoder.decodeRegion(rect,BitmapFactory.Options().apply {
            inPreferredConfig=Bitmap.Config.ARGB_8888
        }) } finally { decoder.recycle() } ?: return null
        var current=decoded
        try {
            val side=min(current.width,current.height)
            if (current.width!=side || current.height!=side) {
                val crop=Bitmap.createBitmap(current,(current.width-side)/2,(current.height-side)/2,side,side)
                if (crop!==current) { current.recycle(); current=crop }
            }
            val rotation=image.imageInfo.rotationDegrees
            if (rotation!=0) {
                val rotated=Bitmap.createBitmap(current,0,0,current.width,current.height,Matrix().apply {
                    postRotate(rotation.toFloat())
                },true)
                if (rotated!==current) { current.recycle(); current=rotated }
            }
            if (current.width>2048) {
                val scaled=Bitmap.createScaledBitmap(current,2048,2048,true)
                if (scaled!==current) { current.recycle(); current=scaled }
            }
            return current
        } catch (t: Throwable) { current.recycle(); throw t }
    }
    private fun showResult(bitmap: Bitmap?, estimate: CountingEngine.Result?) {
        camera?.cameraControl?.enableTorch(false)
        busy=false; result=true
        preview.visibility=View.GONE; resultView.visibility=View.VISIBLE
        resultView.setImage(bitmap,estimate)
        torchButton.visibility=View.GONE
        captureButton.text="ถ่ายใหม่"; captureButton.isEnabled=true
        if (estimate==null) {
            status.text="นับไม่ได้จากภาพนี้"
            score.text=""
            hint.text="ถ่ายใหม่ หรือ นับด้วยตนเอง"
        } else {
            status.text="ประมาณ "+estimate.marks.size+" PCS"
            score.text="คะแนนความน่าเชื่อถือเบื้องต้น "+estimate.score+"% · ไม่ใช่ Accuracy"
            hint.text="ผลประมาณการ — กรุณานับยืนยันด้วยตนเอง\nซูมด้วยสองนิ้วเพื่อตรวจสอบหมายเลข"
        }
    }
    private fun resetToCamera() {
        epoch++; result=false; busy=false; resultView.clear()
        resultView.visibility=View.GONE; preview.visibility=View.VISIBLE
        status.text="จัดสันกระจกให้อยู่ครบในกรอบ"; score.text=""
        hint.text="ถ่ายจากตำแหน่งปลอดภัย · ให้เห็นครบทุกแผ่น"
        torchButton.visibility=View.VISIBLE; torchButton.isEnabled=camera?.cameraInfo?.hasFlashUnit()==true
        captureButton.text="ถ่ายภาพ"; captureButton.isEnabled=capture!=null
        preview.post { bind() }
    }

    private inner class ResultView : View(this@MainActivity) {
        private var bitmap: Bitmap?=null
        private var marks: List<CountingEngine.Mark> = emptyList()
        private var zoom=1f
        private var tx=0f; private var ty=0f
        private val paint=Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val scaleDetector=ScaleGestureDetector(context,object: ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(d: ScaleGestureDetector): Boolean {
                val z=(zoom*d.scaleFactor).coerceIn(1f,10f)
                tx=d.focusX-(d.focusX-tx)*z/zoom
                ty=d.focusY-(d.focusY-ty)*z/zoom
                zoom=z; clamp(); invalidate(); return true
            }
        })
        private val gesture=GestureDetector(context,object: GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: android.view.MotionEvent)=true
            override fun onScroll(e1: android.view.MotionEvent?,e2: android.view.MotionEvent,dx: Float,dy: Float): Boolean {
                if (!scaleDetector.isInProgress) { tx-=dx; ty-=dy; clamp(); invalidate() }
                return true
            }
        })
        fun setImage(b: Bitmap?, e: CountingEngine.Result?) {
            clear(); bitmap=b; marks=e?.marks ?: emptyList(); invalidate()
        }
        fun clear() { bitmap?.recycle(); bitmap=null; marks=emptyList(); zoom=1f; tx=0f; ty=0f; invalidate() }
        private fun clamp() { tx=tx.coerceIn(width*(1-zoom),0f); ty=ty.coerceIn(height*(1-zoom),0f) }
        override fun onTouchEvent(e: MotionEvent): Boolean {
            scaleDetector.onTouchEvent(e); gesture.onTouchEvent(e); return true
        }
        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val b=bitmap ?: return
            val scale=width.toFloat()/b.width*zoom
            c.save(); c.translate(tx,ty); c.scale(scale,scale)
            paint.color=Color.WHITE
            c.drawBitmap(b,0f,0f,paint)
            val dot=max(2f,b.width/500f)
            val textSize=max(11f,b.width/95f)
            val vertical=marks.size>1 && abs(marks.first().x-marks.last().x)>abs(marks.first().y-marks.last().y)
            marks.forEachIndexed { index,m ->
                // Stagger numbered labels along the same ridge. Dot remains at measured center.
                val lane=(index%5-2)*textSize*1.5f
                val lx=if (vertical) m.x else m.x+lane
                val ly=if (vertical) m.y+lane else m.y
                paint.color=Color.BLACK; paint.style=Paint.Style.FILL
                c.drawCircle(m.x,m.y,dot+2,paint)
                paint.color=Color.YELLOW; c.drawCircle(m.x,m.y,dot,paint)
                paint.textSize=textSize; paint.typeface=Typeface.DEFAULT_BOLD
                paint.textAlign=Paint.Align.CENTER
                paint.color=Color.BLACK; paint.style=Paint.Style.STROKE; paint.strokeWidth=3f
                val text=(index+1).toString()
                c.drawText(text,lx,ly-textSize*.4f,paint)
                paint.style=Paint.Style.FILL; paint.color=Color.YELLOW
                c.drawText(text,lx,ly-textSize*.4f,paint)
            }
            c.restore()
        }
    }
}
