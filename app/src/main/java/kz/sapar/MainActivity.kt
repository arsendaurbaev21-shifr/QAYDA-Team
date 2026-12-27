package kz.sapar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.Text

// Ортақ қаңқаның іске қосылуын тексеретін уақытша экран.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Text("QAYDA · Топтық жоба") }
    }
}
