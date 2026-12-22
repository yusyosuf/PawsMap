<?php

use Illuminate\Support\Facades\Route;
use App\Http\Controllers\ReportController;

// Retrieve all animal reports
Route::get('/reports', [ReportController::class, 'index']);

// Retrieve a specific animal report
Route::get('/reports/{report}', [ReportController::class, 'show'])
    ->whereNumber('report');

// Submit a new animal report
Route::post('/reports', [ReportController::class, 'store']);