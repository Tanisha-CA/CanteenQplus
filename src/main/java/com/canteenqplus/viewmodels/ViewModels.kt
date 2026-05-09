package com.canteenqplus.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.canteenqplus.firebase.FirebaseRepository
import com.canteenqplus.models.*
import com.canteenqplus.utils.Constants
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ─── UI State Wrappers ────────────────────────────────────────────────────────

sealed class UiState<out T> {
    object Idle : UiState<Nothing>()
    object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

// ═══════════════════════════════════════════════════════════════════════════════
// AuthViewModel
// ═══════════════════════════════════════════════════════════════════════════════

class AuthViewModel : ViewModel() {

    private val _authState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val authState: StateFlow<UiState<String>> = _authState.asStateFlow()

    private val _currentUser = MutableStateFlow<UserModel?>(null)
    val currentUser: StateFlow<UserModel?> = _currentUser.asStateFlow()

    val isLoggedIn: Boolean get() = FirebaseRepository.isLoggedIn

    init {
        loadCurrentUser()
    }

    private fun loadCurrentUser() {
        val uid = FirebaseRepository.currentUserId ?: return
        viewModelScope.launch {
            val user = FirebaseRepository.getUser(uid)
            _currentUser.value = user
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _authState.value = UiState.Error("Please fill all fields")
            return
        }
        viewModelScope.launch {
            _authState.value = UiState.Loading
            val result = FirebaseRepository.login(email.trim(), password)
            result.fold(
                onSuccess = {
                    loadCurrentUser()
                    _authState.value = UiState.Success(it)
                },
                onFailure = {
                    _authState.value = UiState.Error(it.message ?: "Login failed")
                }
            )
        }
    }

    fun signup(name: String, email: String, password: String, confirmPassword: String) {
        if (name.isBlank() || email.isBlank() || password.isBlank()) {
            _authState.value = UiState.Error("Please fill all fields")
            return
        }
        if (password != confirmPassword) {
            _authState.value = UiState.Error("Passwords do not match")
            return
        }
        if (password.length < 6) {
            _authState.value = UiState.Error("Password must be at least 6 characters")
            return
        }
        viewModelScope.launch {
            _authState.value = UiState.Loading
            val result = FirebaseRepository.signup(name.trim(), email.trim(), password)
            result.fold(
                onSuccess = {
                    loadCurrentUser()
                    _authState.value = UiState.Success(it)
                },
                onFailure = {
                    _authState.value = UiState.Error(it.message ?: "Signup failed")
                }
            )
        }
    }

    fun logout() {
        FirebaseRepository.logout()
        _currentUser.value = null
        _authState.value = UiState.Idle
    }

    fun resetState() {
        _authState.value = UiState.Idle
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// QueueViewModel
// ═══════════════════════════════════════════════════════════════════════════════

class QueueViewModel : ViewModel() {

    private val _shopQueue = MutableStateFlow(ShopQueueModel())
    val shopQueue: StateFlow<ShopQueueModel> = _shopQueue.asStateFlow()

    private val _userToken = MutableStateFlow<TokenModel?>(null)
    val userToken: StateFlow<TokenModel?> = _userToken.asStateFlow()

    private val _tokenGenState = MutableStateFlow<UiState<TokenModel>>(UiState.Idle)
    val tokenGenState: StateFlow<UiState<TokenModel>> = _tokenGenState.asStateFlow()

    private val _notificationSentNear = MutableStateFlow(false)
    private val _notificationSentNow = MutableStateFlow(false)

    /** Tokens ahead for current user */
    val tokensAhead: StateFlow<Int> = combine(_shopQueue, _userToken) { queue, token ->
        if (token == null) 0
        else queue.tokensAhead(token.tokenNumber)
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    /** Estimated wait in seconds */
    val estimatedWaitSeconds: StateFlow<Int> = combine(_shopQueue, _userToken) { queue, token ->
        if (token == null) 0
        else {
            val shop = ShopType.valueOf(token.shopType)
            queue.estimatedWaitSeconds(token.tokenNumber, shop.avgServiceTimeSeconds)
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun startObserving(shopType: ShopType) {
        val uid = FirebaseRepository.currentUserId ?: return

        viewModelScope.launch {
            FirebaseRepository.observeShopQueue(shopType).collect { queue ->
                _shopQueue.value = queue
            }
        }

        viewModelScope.launch {
            FirebaseRepository.observeUserToken(uid, shopType).collect { token ->
                _userToken.value = token
            }
        }
    }

    fun generateToken(shopType: ShopType, extraInfo: String = "") {
        val uid = FirebaseRepository.currentUserId ?: return
        viewModelScope.launch {
            _tokenGenState.value = UiState.Loading
            // Fetch user name
            val user = FirebaseRepository.getUser(uid)
            val name = user?.name ?: "User"
            val result = FirebaseRepository.generateToken(uid, name, shopType, extraInfo)
            result.fold(
                onSuccess = { _tokenGenState.value = UiState.Success(it) },
                onFailure = { _tokenGenState.value = UiState.Error(it.message ?: "Failed") }
            )
        }
    }

    fun resetState() {
        _tokenGenState.value = UiState.Idle
    }

    /** Returns progress 0f..1f for animated progress bar */
    fun queueProgress(maxDisplay: Int = 20): Float {
        val token = _userToken.value ?: return 0f
        val current = _shopQueue.value.currentToken
        val ahead = token.tokenNumber - current
        return if (ahead <= 0) 1f
        else (1f - (ahead.toFloat() / maxDisplay)).coerceIn(0f, 1f)
    }
}

// ═══════════════════════════════════════════════════════════════════════════════
// AdminViewModel
// ═══════════════════════════════════════════════════════════════════════════════

class AdminViewModel : ViewModel() {

    private val _queueList = MutableStateFlow<List<TokenModel>>(emptyList())
    val queueList: StateFlow<List<TokenModel>> = _queueList.asStateFlow()

    private val _shopQueue = MutableStateFlow(ShopQueueModel())
    val shopQueue: StateFlow<ShopQueueModel> = _shopQueue.asStateFlow()

    private val _actionState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val actionState: StateFlow<UiState<String>> = _actionState.asStateFlow()

    private var currentShop: ShopType = ShopType.CANTEEN

    fun startObserving(shopType: ShopType) {
        currentShop = shopType
        viewModelScope.launch {
            FirebaseRepository.observeShopQueue(shopType).collect {
                _shopQueue.value = it
            }
        }
        viewModelScope.launch {
            FirebaseRepository.observeQueueList(shopType).collect {
                _queueList.value = it
            }
        }
    }

    fun advanceToken() {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            val result = FirebaseRepository.advanceToNextToken(currentShop)
            result.fold(
                onSuccess = { _actionState.value = UiState.Success("Advanced to token $it") },
                onFailure = { _actionState.value = UiState.Error(it.message ?: "Failed") }
            )
        }
    }

    fun markCompleted(uid: String) {
        viewModelScope.launch {
            FirebaseRepository.markTokenCompleted(uid, currentShop)
        }
    }

    fun resetQueue() {
        viewModelScope.launch {
            _actionState.value = UiState.Loading
            val result = FirebaseRepository.resetQueue(currentShop)
            result.fold(
                onSuccess = { _actionState.value = UiState.Success("Queue reset!") },
                onFailure = { _actionState.value = UiState.Error(it.message ?: "Failed") }
            )
        }
    }

    fun resetActionState() {
        _actionState.value = UiState.Idle
    }

    /** Waiting tokens only */
    val waitingQueue: StateFlow<List<TokenModel>> = _queueList
        .map { it.filter { t -> t.status == TokenStatus.WAITING } }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
}
