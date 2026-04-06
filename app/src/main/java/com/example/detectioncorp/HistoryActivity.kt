package com.example.detectioncorp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.detectioncorp.data.FireEvent
import com.google.firebase.database.*

class HistoryActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private val database = FirebaseDatabase.getInstance().getReference("fire_logs")
    private val logList = mutableListOf<FireEvent>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_history)

        recyclerView = findViewById(R.id.historyRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        fetchFireLogs()
    }

    private fun fetchFireLogs() {
        database.orderByChild("timestamp").addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                logList.clear()
                for (data in snapshot.children) {
                    val event = data.getValue(FireEvent::class.java)
                    if (event != null) logList.add(0, event) // Latest first
                }
                // We will create the Adapter in the next step
                recyclerView.adapter = HistoryAdapter(logList)
            }

            override fun onCancelled(error: DatabaseError) {
                Toast.makeText(this@HistoryActivity, "Database Error: ${error.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}