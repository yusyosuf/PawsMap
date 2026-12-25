<?php

namespace App\Http\Controllers;

use App\Models\Report;
use Illuminate\Http\Request;
use Illuminate\View\View;
use Illuminate\Validation\Rule;

class DashboardController extends Controller
{
    public function index(Request $request): View
    {
        // Validate search and filter inputs
        $validated = $request->validate([
            'search' => ['nullable', 'string', 'max:255'],

            'category' => [
                'nullable',
                Rule::in([
                    'Needs Help',
                    'Feeding Spot',
                    'Up for Adoption'
                ])
            ],

            'date' => ['nullable', 'date_format:Y-m-d']
        ]);

        // Dashboard statistics
        $totalReports = Report::count();

        $needsHelp = Report::where(
            'category',
            'Needs Help'
        )->count();

        $feedingSpot = Report::where(
            'category',
            'Feeding Spot'
        )->count();

        $upForAdoption = Report::where(
            'category',
            'Up for Adoption'
        )->count();

        // Retrieve reports
        $query = Report::query();

        // Search reports
        if ($request->filled('search')) {

            $search = trim($validated['search']);

            $query->where(function ($q) use ($search) {

                $q->where('username', 'like', "%{$search}%")
                    ->orWhere('location', 'like', "%{$search}%")
                    ->orWhere('description', 'like', "%{$search}%")
                    ->orWhere('category', 'like', "%{$search}%");

            });
        }

        // Filter by category
        if ($request->filled('category')) {

            $query->where(
                'category',
                $validated['category']
            );

        }

        // Filter by date in Malaysian time
        if ($request->filled('date')) {

            $start = \Carbon\Carbon::parse(
                $validated['date'],
                'Asia/Kuala_Lumpur'
            )->startOfDay();

            $end = $start->copy()->addDay();

            $query->where(
                'created_at',
                '>=',
                $start->utc()
            )->where(
                'created_at',
                '<',
                $end->utc()
            );

        }

        // Latest reports first
        $reports = $query
            ->latest()
            ->orderByDesc('id')
            ->paginate(9)
            ->withQueryString();

        // Display dashboard
        return view('dashboard', compact(
            'reports',
            'totalReports',
            'needsHelp',
            'feedingSpot',
            'upForAdoption'
        ));
    }
}