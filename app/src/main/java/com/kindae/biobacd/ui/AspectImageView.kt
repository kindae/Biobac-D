package com.kindae.biobacd.ui

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView

/** Image dont la hauteur est réservée d'avance d'après son rapport largeur/hauteur. */
class AspectImageView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    AppCompatImageView(context, attrs) {

    private var imageWidth = 4
    private var imageHeight = 3

    /** Largeur maximale d'affichage en pixels (les petits schémas ne sont pas étirés). */
    var maxDisplayWidth = Int.MAX_VALUE

    fun setImageSize(width: Int, height: Int) {
        imageWidth = width.coerceAtLeast(1)
        imageHeight = height.coerceAtLeast(1)
        requestLayout()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec).coerceAtMost(maxDisplayWidth)
        setMeasuredDimension(width, (width.toLong() * imageHeight / imageWidth).toInt())
    }
}
