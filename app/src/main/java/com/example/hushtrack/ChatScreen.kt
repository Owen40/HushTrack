package com.example.hushtrack

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

data class Message(
    val text: String = "",
    val senderId: String = "",
    val timestamp: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(chatId: String, currentUserId: String) {
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
    var newMessage by remember { mutableStateOf("") }

    LaunchedEffect(chatId) {
        val db = FirebaseFirestore.getInstance()
        db.collection("chats").document(chatId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Handle error
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    messages = snapshot.toObjects(Message::class.java)
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(messages) { message ->
                Text(text = "${message.senderId}: ${message.text}")
            }
        }
        TextField(
            value = newMessage,
            onValueChange = { newMessage = it },
            label = { Text("New message") }
        )
        Button(onClick = {
            if (newMessage.isNotBlank()) {
                val db = FirebaseFirestore.getInstance()
                val message = Message(
                    text = newMessage,
                    senderId = currentUserId,
                    timestamp = System.currentTimeMillis()
                )
                db.collection("chats").document(chatId).collection("messages").add(message)
                newMessage = ""
            }
        }) {
            Text("Send")
        }
    }
}
