import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  styleUrls: ['./app.component.scss']
})
export class AppComponent {
  title = 'test';
  externalUrl: string = 'https://sis-t.redsys.es:25443/sis/realizarPago';
}
