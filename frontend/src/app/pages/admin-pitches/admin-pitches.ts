import { CurrencyPipe } from '@angular/common';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { AdminService } from '../../core/admin.service';
import { errorMessage } from '../../core/api';
import { DataService } from '../../core/data.service';
import { Facility, Feature, Pitch, PitchFormat } from '../../core/models';

/** Admin page: manage facilities, pitches (incl. photo upload) and features. */
@Component({
  selector: 'app-admin-pitches',
  imports: [ReactiveFormsModule, CurrencyPipe],
  templateUrl: './admin-pitches.html',
})
export class AdminPitchesPage implements OnInit {
  private admin = inject(AdminService);
  private data = inject(DataService);
  private fb = inject(FormBuilder);

  pitches: Pitch[] = [];
  facilities: Facility[] = [];
  features: Feature[] = [];
  error = '';
  message = '';
  photoVersion = Date.now();   // forces the <img> to reload after an upload

  pitchForm = this.fb.nonNullable.group({
    facilityId: [0, [Validators.required, Validators.min(1)]],
    name: ['', [Validators.required, Validators.maxLength(50)]],
    format: ['FIVE' as PitchFormat, Validators.required],
    pricePerHour: [20000, [Validators.required, Validators.min(0)]],
  });
  selectedFeatureIds = new Set<number>();

  facilityForm = this.fb.nonNullable.group({
    name: ['', Validators.required],
    address: ['', Validators.required],
    opensAt: ['08:00', Validators.required],
    closesAt: ['22:00', Validators.required],
  });

  featureForm = this.fb.nonNullable.group({ name: ['', Validators.required] });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.admin.pitches().subscribe({ next: (p) => (this.pitches = p), error: (e) => this.fail(e) });
    this.data.facilities().subscribe((f) => (this.facilities = f));
    this.data.features().subscribe((f) => (this.features = f));
  }

  private fail(e: unknown): void {
    this.error = errorMessage(e);
    this.message = '';
  }

  private ok(text: string): void {
    this.message = text;
    this.error = '';
    this.load();
  }

  toggleFeature(id: number, checked: boolean): void {
    checked ? this.selectedFeatureIds.add(id) : this.selectedFeatureIds.delete(id);
  }

  createPitch(): void {
    const v = this.pitchForm.getRawValue();
    this.admin
      .createPitch({ ...v, active: true, featureIds: [...this.selectedFeatureIds] })
      .subscribe({
        next: (p) => {
          this.pitchForm.reset();
          this.selectedFeatureIds.clear();
          this.ok(`Pitch "${p.name}" created.`);
        },
        error: (e) => this.fail(e),
      });
  }

  /** Activates / deactivates a pitch (keeps everything else unchanged). */
  toggleActive(p: Pitch): void {
    const featureIds = this.features.filter((f) => p.features.includes(f.name)).map((f) => f.id);
    this.admin
      .updatePitch(p.id, {
        facilityId: p.facilityId,
        name: p.name,
        format: p.format,
        pricePerHour: p.pricePerHour,
        active: !p.active,
        featureIds,
      })
      .subscribe({ next: () => this.ok(`Pitch "${p.name}" ${p.active ? 'deactivated' : 'activated'}.`), error: (e) => this.fail(e) });
  }

  /** multipart/form-data upload of the selected image file. */
  uploadPhoto(p: Pitch, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (file.size > 2 * 1024 * 1024) {
      this.error = 'The file is too large (max. 2 MB).';
      return;
    }
    this.admin.uploadPhoto(p.id, file).subscribe({
      next: () => {
        this.photoVersion = Date.now();
        this.ok(`Photo uploaded for "${p.name}".`);
      },
      error: (e) => this.fail(e),
    });
    input.value = '';
  }

  photoUrl(p: Pitch): string {
    return `${this.data.photoUrl(p.id)}?v=${this.photoVersion}`;
  }

  createFacility(): void {
    const v = this.facilityForm.getRawValue();
    this.admin.createFacility(v).subscribe({
      next: (f) => {
        this.facilityForm.reset();
        this.ok(`Facility "${f.name}" created.`);
      },
      error: (e) => this.fail(e),
    });
  }

  deleteFacility(f: Facility): void {
    this.admin.deleteFacility(f.id).subscribe({ next: () => this.ok(`Facility "${f.name}" deleted.`), error: (e) => this.fail(e) });
  }

  createFeature(): void {
    this.admin.createFeature(this.featureForm.getRawValue().name).subscribe({
      next: (f) => {
        this.featureForm.reset();
        this.ok(`Feature "${f.name}" created.`);
      },
      error: (e) => this.fail(e),
    });
  }

  deleteFeature(f: Feature): void {
    this.admin.deleteFeature(f.id).subscribe({ next: () => this.ok(`Feature "${f.name}" deleted.`), error: (e) => this.fail(e) });
  }
}
