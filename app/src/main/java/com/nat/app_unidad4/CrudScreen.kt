package com.nat.app_unidad4

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MarkunreadMailbox
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.crashlytics
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.firestore.FirebaseFirestore

data class RegistroItem(
    val id: String = "",
    val nombre: String = "",
    val apellido: String = "",
    val telefono: String = "",
    val correoElectronico: String = "",
    val empresa: String = "",
    val estado: String = "",
    val ciudad: String = "",
    val direccion: String = "",
    val codigoPostal: String = "",
    val usuarioEmail: String = "",
    val usuarioUid: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrudScreen(
    onSignOut: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val firestore = remember { FirebaseFirestore.getInstance() }
    val realtimeDb = remember { FirebaseDatabase.getInstance().getReference("estado_en_vivo") }
    val currentUser = auth.currentUser

    var registros by remember { mutableStateOf<List<RegistroItem>>(emptyList()) }
    var totalRealtime by remember { mutableIntStateOf(0) }
    var ultimoEvento by remember { mutableStateOf("Sin actividad reciente") }
    var mensajeEstado by remember { mutableStateOf<String?>(null) }

    // Estados para diálogo Crear / Editar (9 campos requeridos)
    var mostrarDialogo by remember { mutableStateOf(false) }
    var itemEditando by remember { mutableStateOf<RegistroItem?>(null) }
    var nombreInput by remember { mutableStateOf("") }
    var apellidoInput by remember { mutableStateOf("") }
    var telefonoInput by remember { mutableStateOf("") }
    var correoInput by remember { mutableStateOf("") }
    var empresaInput by remember { mutableStateOf("") }
    var estadoInput by remember { mutableStateOf("") }
    var ciudadInput by remember { mutableStateOf("") }
    var direccionInput by remember { mutableStateOf("") }
    var codigoPostalInput by remember { mutableStateOf("") }

    fun limpiarFormulario() {
        nombreInput = ""
        apellidoInput = ""
        telefonoInput = ""
        correoInput = ""
        empresaInput = ""
        estadoInput = ""
        ciudadInput = ""
        direccionInput = ""
        codigoPostalInput = ""
    }

    // Escuchar Cloud Firestore en tiempo real
    DisposableEffect(Unit) {
        val registration = firestore.collection("registros")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    mensajeEstado = "Error Firestore: ${error.localizedMessage}"
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val lista = snapshot.documents.map { doc ->
                        RegistroItem(
                            id = doc.id,
                            nombre = doc.getString("nombre") ?: "",
                            apellido = doc.getString("apellido") ?: "",
                            telefono = doc.getString("telefono") ?: "",
                            correoElectronico = doc.getString("correoElectronico") ?: "",
                            empresa = doc.getString("empresa") ?: "",
                            estado = doc.getString("estado") ?: "",
                            ciudad = doc.getString("ciudad") ?: "",
                            direccion = doc.getString("direccion") ?: "",
                            codigoPostal = doc.getString("codigoPostal") ?: "",
                            usuarioEmail = doc.getString("usuarioEmail") ?: "",
                            usuarioUid = doc.getString("usuarioUid") ?: ""
                        )
                    }
                    registros = lista
                    realtimeDb.child("totalRegistros").setValue(lista.size)
                }
            }
        onDispose { registration.remove() }
    }

    // Escuchar Realtime Database en vivo
    DisposableEffect(Unit) {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalRealtime = snapshot.child("totalRegistros").getValue(Int::class.java) ?: 0
                ultimoEvento = snapshot.child("ultimoEvento").getValue(String::class.java)
                    ?: "Conectado a Realtime DB"
            }

            override fun onCancelled(error: DatabaseError) {
                mensajeEstado = "Error Realtime DB: ${error.message}"
            }
        }
        realtimeDb.addValueEventListener(listener)
        onDispose { realtimeDb.removeEventListener(listener) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Gestión Unidad 4", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = currentUser?.email ?: "Usuario autenticado",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            Firebase.crashlytics.log("Cierre de sesión manual: ${currentUser?.email}")
                            auth.signOut()
                            onSignOut()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Cerrar sesión"
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    itemEditando = null
                    limpiarFormulario()
                    mostrarDialogo = true
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo registro")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // Tarjeta de estado en vivo (Realtime Database) + Botón de prueba Crashlytics
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Realtime Database (En vivo): $totalRealtime registros",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Último evento: $ultimoEvento",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            Firebase.crashlytics.setUserId(currentUser?.uid ?: "anonimo")
                            Firebase.crashlytics.log("Fallo de prueba disparado desde CrudScreen")
                            throw RuntimeException("Prueba controlada de Firebase Crashlytics - Unidad 4")
                        },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Default.BugReport, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Forzar fallo (Crashlytics)")
                    }
                }
            }

            if (mensajeEstado != null) {
                Text(
                    text = mensajeEstado!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            if (registros.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("No hay registros aún en Firestore.")
                    Text(
                        text = "Presiona el botón + para agregar el primero.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(registros, key = { it.id }) { item ->
                        val nombreCompleto = "${item.nombre} ${item.apellido}".trim()
                            .ifEmpty { "Sin nombre" }

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = nombreCompleto,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (item.empresa.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Business,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                            Text(item.empresa, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    if (item.telefono.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Phone,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                            Text(item.telefono, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (item.correoElectronico.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Email,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                            Text(item.correoElectronico, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (item.direccion.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.Home,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                            Text(item.direccion, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    val ubicacion = listOf(item.ciudad, item.estado, item.codigoPostal)
                                        .filter { it.isNotBlank() }
                                        .joinToString(", ")
                                    if (ubicacion.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.LocationCity,
                                                contentDescription = null,
                                                modifier = Modifier.padding(end = 4.dp)
                                            )
                                            Text(ubicacion, style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Registrado por: ${item.usuarioEmail}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            itemEditando = item
                                            nombreInput = item.nombre
                                            apellidoInput = item.apellido
                                            telefonoInput = item.telefono
                                            correoInput = item.correoElectronico
                                            empresaInput = item.empresa
                                            estadoInput = item.estado
                                            ciudadInput = item.ciudad
                                            direccionInput = item.direccion
                                            codigoPostalInput = item.codigoPostal
                                            mostrarDialogo = true
                                        }
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar")
                                    }
                                    IconButton(
                                        onClick = {
                                            val nombreEliminado = "${item.nombre} ${item.apellido}".trim()
                                                .ifEmpty { "Registro" }
                                            firestore.collection("registros")
                                                .document(item.id)
                                                .delete()
                                                .addOnSuccessListener {
                                                    realtimeDb.child("ultimoEvento")
                                                        .setValue("Eliminado: $nombreEliminado")
                                                }
                                                .addOnFailureListener { e ->
                                                    mensajeEstado = "Error al eliminar: ${e.localizedMessage}"
                                                }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Eliminar",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogo) {
        AlertDialog(
            onDismissRequest = { mostrarDialogo = false },
            title = {
                Text(if (itemEditando == null) "Nuevo registro" else "Editar registro")
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nombreInput,
                        onValueChange = { nombreInput = it },
                        label = { Text("Nombre") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apellidoInput,
                        onValueChange = { apellidoInput = it },
                        label = { Text("Apellido") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = telefonoInput,
                        onValueChange = { telefonoInput = it },
                        label = { Text("Teléfono") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = correoInput,
                        onValueChange = { correoInput = it },
                        label = { Text("Correo electrónico") },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = empresaInput,
                        onValueChange = { empresaInput = it },
                        label = { Text("Empresa") },
                        leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = estadoInput,
                        onValueChange = { estadoInput = it },
                        label = { Text("Estado") },
                        leadingIcon = { Icon(Icons.Default.Map, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ciudadInput,
                        onValueChange = { ciudadInput = it },
                        label = { Text("Ciudad") },
                        leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = direccionInput,
                        onValueChange = { direccionInput = it },
                        label = { Text("Dirección") },
                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = codigoPostalInput,
                        onValueChange = { codigoPostalInput = it },
                        label = { Text("Código Postal") },
                        leadingIcon = { Icon(Icons.Default.MarkunreadMailbox, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nombreLimpio = nombreInput.trim()
                        val apellidoLimpio = apellidoInput.trim()
                        val telefonoLimpio = telefonoInput.trim()
                        val correoLimpio = correoInput.trim()
                        val empresaLimpia = empresaInput.trim()
                        val estadoLimpio = estadoInput.trim()
                        val ciudadLimpia = ciudadInput.trim()
                        val direccionLimpia = direccionInput.trim()
                        val cpLimpio = codigoPostalInput.trim()

                        if (nombreLimpio.isEmpty() && apellidoLimpio.isEmpty()) return@Button

                        val nombreEtiqueta = "$nombreLimpio $apellidoLimpio".trim()

                        val datos = hashMapOf(
                            "nombre" to nombreLimpio,
                            "apellido" to apellidoLimpio,
                            "telefono" to telefonoLimpio,
                            "correoElectronico" to correoLimpio,
                            "empresa" to empresaLimpia,
                            "estado" to estadoLimpio,
                            "ciudad" to ciudadLimpia,
                            "direccion" to direccionLimpia,
                            "codigoPostal" to cpLimpio,
                            "usuarioEmail" to (currentUser?.email ?: "desconocido"),
                            "usuarioUid" to (currentUser?.uid ?: "")
                        )

                        if (itemEditando == null) {
                            firestore.collection("registros")
                                .add(datos)
                                .addOnSuccessListener {
                                    realtimeDb.child("ultimoEvento")
                                        .setValue("Creado: $nombreEtiqueta")
                                    mostrarDialogo = false
                                }
                                .addOnFailureListener { e ->
                                    mensajeEstado = "Error al guardar: ${e.localizedMessage}"
                                }
                        } else {
                            firestore.collection("registros")
                                .document(itemEditando!!.id)
                                .set(datos)
                                .addOnSuccessListener {
                                    realtimeDb.child("ultimoEvento")
                                        .setValue("Actualizado: $nombreEtiqueta")
                                    mostrarDialogo = false
                                }
                                .addOnFailureListener { e ->
                                    mensajeEstado = "Error al actualizar: ${e.localizedMessage}"
                                }
                        }
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogo = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}