package com.kmou.capstondesignarchive.Bookmark

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.kmou.capstondesignarchive.R
import com.kmou.capstondesignarchive.Home.ContentItem
import com.kmou.capstondesignarchive.Home.DetailActivity

class BookmarkAdapter(private val items: List<ContentItem>) : RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BookmarkViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.content_card, parent, false)
        return BookmarkViewHolder(view)
    }

    override fun onBindViewHolder(holder: BookmarkViewHolder, position: Int) {
        val item = items[position]
        holder.bind(item)
        holder.itemView.setOnClickListener {
            val intent = Intent(it.context, DetailActivity::class.java).apply {
                putExtra("documentId", item.id)
            }
            it.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = items.size

    class BookmarkViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imageView: ImageView = itemView.findViewById(R.id.item_image)
        private val titleView: TextView = itemView.findViewById(R.id.item_title)
        private val subtitleView: TextView = itemView.findViewById(R.id.item_subtitle)

        fun bind(item: ContentItem) {
            titleView.text = item.title
            subtitleView.text = item.subtitle

            if (item.imageData != null) {
                Glide.with(itemView.context)
                    .load(item.imageData)
                    .into(imageView)
            } else {
                // Placeholder or default image
                imageView.setImageResource(android.R.drawable.ic_menu_gallery)
            }
        }
    }
}
