<?php

use Illuminate\Support\Facades\Route;
use App\Http\Controllers\DashboardController;

// PawsMap Community Dashboard
Route::get('/', [DashboardController::class, 'index'])
    ->name('dashboard');