<?php

namespace App\Http\Controllers;

use App\Models\Report;
use Illuminate\Http\Request;
use Illuminate\Http\JsonResponse;
use Illuminate\Validation\Rule;

class ReportController extends Controller
{
    /**
     * Retrieve all animal reports.
     */
    public function index(): JsonResponse
    {
        $reports = Report::query()
            ->latest()
            ->orderByDesc('id')
            ->get()
            ->makeHidden(['device_info']);

        return response()->json([
            'success' => true,
            'message' => 'Reports retrieved successfully.',
            'total' => $reports->count(),
            'data' => $reports
        ], 200);
    }

    /**
     * Retrieve a specific animal report.
     */
    public function show(Report $report): JsonResponse
    {
        return response()->json([
            'success' => true,
            'message' => 'Report retrieved successfully.',
            'data' => $report->makeHidden(['device_info'])
        ], 200);
    }

    /**
     * Store a new animal report.
     */
    public function store(Request $request): JsonResponse
    {
        $validated = $request->validate([

            'username' => [
                'required',
                'string',
                'max:100'
            ],

            'category' => [
                'required',
                Rule::in([
                    'Needs Help',
                    'Feeding Spot',
                    'Up for Adoption'
                ])
            ],

            'description' => [
                'required',
                'string',
                'min:5',
                'max:2000'
            ],

            'location' => [
                'required',
                'string',
                'max:255'
            ],

            'latitude' => [
                'required',
                'numeric',
                'between:-90,90'
            ],

            'longitude' => [
                'required',
                'numeric',
                'between:-180,180'
            ],

            'device_info' => [
                'required',
                'string',
                'max:500'
            ]

        ]);

        $report = Report::create($validated);

        return response()->json([
            'success' => true,
            'message' => 'Animal report submitted successfully.',
            'data' => $report->makeHidden(['device_info'])
        ], 201);
    }
}