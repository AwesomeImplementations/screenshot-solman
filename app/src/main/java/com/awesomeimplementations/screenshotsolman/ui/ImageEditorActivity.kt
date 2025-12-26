package com.awesomeimplementations.screenshotsolman.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.awesomeimplementations.screenshotsolman.R
import com.yalantis.ucrop.UCrop
import ja.burhanrashid52.photoeditor.OnPhotoEditorListener
import ja.burhanrashid52.photoeditor.PhotoEditor
import ja.burhanrashid52.photoeditor.PhotoEditorView
import ja.burhanrashid52.photoeditor.ViewType
import ja.burhanrashid52.photoeditor.shape.ShapeBuilder
import ja.burhanrashid52.photoeditor.shape.ShapeType
import java.io.File

class ImageEditorActivity : AppCompatActivity(), OnPhotoEditorListener {

    private lateinit var photoEditorView: PhotoEditorView
    private lateinit var photoEditor: PhotoEditor
    private lateinit var btnCrop: ImageView
    private lateinit var btnBrush: ImageView
    private lateinit var btnText: ImageView
    private lateinit var btnUndo: ImageView
    private lateinit var btnSave: ImageView
    
    private lateinit var settingsLayout: View
    private lateinit var brushSizeSeekBar: SeekBar
    private lateinit var colorRecyclerView: RecyclerView

    private var sourceUri: Uri? = null
    private var currentUri: Uri? = null
    
    private val colors = listOf(
        Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW, 
        Color.CYAN, Color.MAGENTA, Color.WHITE, Color.BLACK,
        Color.DKGRAY, Color.LTGRAY
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_image_editor)

        initViews()
        
        sourceUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra("image_uri", Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra("image_uri")
        }

        if (sourceUri == null) {
            Toast.makeText(this, "No image provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        
        currentUri = sourceUri
        setupPhotoEditor()
        loadImage(currentUri!!)
        setupListeners()
        setupColorPicker()
    }

    private fun initViews() {
        photoEditorView = findViewById(R.id.photoEditorView)
        btnCrop = findViewById(R.id.btnCrop)
        btnBrush = findViewById(R.id.btnBrush)
        btnText = findViewById(R.id.btnText)
        btnUndo = findViewById(R.id.btnUndo)
        btnSave = findViewById(R.id.btnSave)
        
        settingsLayout = findViewById(R.id.settingsLayout)
        brushSizeSeekBar = findViewById(R.id.brushSizeSeekBar)
        colorRecyclerView = findViewById(R.id.colorRecyclerView)
    }

    private fun setupPhotoEditor() {
        photoEditor = PhotoEditor.Builder(this, photoEditorView)
            .setPinchTextScalable(false) // Disable pinch to ensure clicks work reliably
            .build()
            
        photoEditor.setOnPhotoEditorListener(this)
        photoEditor.setShape(ShapeBuilder()
            .withShapeType(ShapeType.Brush)
            .withShapeSize(20f)
            .withShapeColor(Color.RED))
    }
    
    private fun setupColorPicker() {
        colorRecyclerView.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        colorRecyclerView.adapter = ColorPickerAdapter(colors) { color ->
            photoEditor.setShape(ShapeBuilder()
                .withShapeType(ShapeType.Brush)
                .withShapeSize(brushSizeSeekBar.progress.toFloat())
                .withShapeColor(color))
        }
    }

    private fun loadImage(uri: Uri) {
        photoEditorView.source.setImageURI(uri)
    }

    private fun setupListeners() {
        btnCrop.setOnClickListener {
            settingsLayout.visibility = View.GONE
            startCrop(currentUri!!)
        }

        btnBrush.setOnClickListener {
            photoEditor.setBrushDrawingMode(true)
            settingsLayout.visibility = if (settingsLayout.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        
        brushSizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                photoEditor.setShape(ShapeBuilder()
                    .withShapeType(ShapeType.Brush)
                    .withShapeSize(progress.toFloat()))
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        btnText.setOnClickListener {
            settingsLayout.visibility = View.GONE
            showTextDialog()
        }

        btnUndo.setOnClickListener {
            photoEditor.undo()
        }

        btnSave.setOnClickListener {
            saveImage()
        }
    }

    private fun startCrop(uri: Uri) {
        val destinationFileName = "cropped_${System.currentTimeMillis()}.jpg"
        val destinationFile = File(cacheDir, destinationFileName)
        val destinationUri = Uri.fromFile(destinationFile)

        val options = UCrop.Options()
        options.setFreeStyleCropEnabled(true)
        options.setCompressionQuality(100)
        
        UCrop.of(uri, destinationUri)
            .withOptions(options)
            .start(this)
    }

    private var currentTextEntity: View? = null

    private fun showTextDialog(rootView: View? = null, currentText: String = "", currentColor: Int = Color.WHITE) {
        val builder = AlertDialog.Builder(this)
        val view = layoutInflater.inflate(R.layout.dialog_add_text, null)
        builder.setView(view)

        val input = view.findViewById<EditText>(R.id.add_text_edit_text)
        val colorRecycler = view.findViewById<RecyclerView>(R.id.add_text_color_recycler_view)
        val sizeSeekBar = view.findViewById<SeekBar>(R.id.add_text_size_seekbar)
        
        input.setText(currentText)
        if (currentText.isNotEmpty()) {
            input.setSelection(currentText.length)
        }
        
        var selectedColor = currentColor
        input.setTextColor(selectedColor)
        
        // Highlight the selected text view
        if (rootView != null) {
            currentTextEntity?.setBackgroundResource(0) // Clear previous
            currentTextEntity = rootView
            currentTextEntity?.setBackgroundResource(R.drawable.text_border)
            
            // Set initial progress based on scale
            val currentScale = rootView.scaleX
            sizeSeekBar.progress = (currentScale * 20).toInt().coerceIn(0, 100)
        } else {
            // Enable slider for new text too
            sizeSeekBar.progress = 20
        }
        
        colorRecycler.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        colorRecycler.adapter = ColorPickerAdapter(colors) { color ->
            selectedColor = color
            input.setTextColor(color)
        }
        
        var pendingScale = -1f
        
        sizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val scale = progress / 20f
                if (rootView != null) {
                    rootView.scaleX = scale
                    rootView.scaleY = scale
                } else {
                    pendingScale = scale
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        builder.setPositiveButton("OK") { _, _ ->
            val text = input.text.toString()
            if (text.isNotEmpty()) {
                if (rootView != null) {
                    photoEditor.editText(rootView, text, selectedColor)
                } else {
                    photoEditor.addText(text, selectedColor)
                    
                    // Apply pending scale to the newly added view
                    if (pendingScale > 0) {
                        // The new view is the last child of photoEditorView
                        val childCount = photoEditorView.childCount
                        if (childCount > 0) {
                            val newView = photoEditorView.getChildAt(childCount - 1)
                            newView.scaleX = pendingScale
                            newView.scaleY = pendingScale
                        }
                    }
                    
                    Toast.makeText(this, "Tap text to edit", Toast.LENGTH_SHORT).show()
                }
            }
        }
        builder.setNegativeButton("Cancel") { dialog, _ -> 
            dialog.cancel() 
        }
        
        builder.show()
    }

    override fun onEditTextChangeListener(rootView: View, text: String, colorCode: Int) {
        showTextDialog(rootView, text, colorCode)
    }

    override fun onAddViewListener(viewType: ViewType, numberOfAddedViews: Int) {}
    override fun onRemoveViewListener(viewType: ViewType, numberOfAddedViews: Int) {}
    override fun onStartViewChangeListener(viewType: ViewType) {}
    override fun onStopViewChangeListener(viewType: ViewType) {}
    override fun onTouchSourceImage(event: MotionEvent) {
        // Clear selection when touching background
        currentTextEntity?.setBackgroundResource(0)
        currentTextEntity = null
    }

    private fun saveImage() {
        // Clear any selection border before saving
        currentTextEntity?.setBackgroundResource(0)
        currentTextEntity = null
        
        // Save to a temporary file and return the URI
        val file = File(cacheDir, "edited_${System.currentTimeMillis()}.jpg")
        
        try {
            // Check permissions if needed, but cacheDir is safe
            photoEditor.saveAsFile(file.absolutePath, object : PhotoEditor.OnSaveListener {
                override fun onSuccess(imagePath: String) {
                    val resultIntent = Intent()
                    resultIntent.putExtra("saved_image_uri", Uri.fromFile(File(imagePath)))
                    setResult(Activity.RESULT_OK, resultIntent)
                    finish()
                }

                override fun onFailure(exception: Exception) {
                    Toast.makeText(this@ImageEditorActivity, "Save failed: ${exception.message}", Toast.LENGTH_SHORT).show()
                }
            })
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            val resultUri = UCrop.getOutput(data!!)
            if (resultUri != null) {
                currentUri = resultUri
                loadImage(currentUri!!)
                // Clear previous edits as the underlying image changed? 
                // PhotoEditor works on the view. If we change the source image, the view resets.
                // Ideally we should save current edits before cropping, but that's complex.
                // For now, cropping resets other edits or is done first.
                photoEditor.clearAllViews() 
            }
        } else if (resultCode == UCrop.RESULT_ERROR) {
            val cropError = UCrop.getError(data!!)
            Toast.makeText(this, "Crop error: ${cropError?.message}", Toast.LENGTH_SHORT).show()
        }
    }
}
