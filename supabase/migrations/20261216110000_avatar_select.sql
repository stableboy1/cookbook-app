-- Uploading (with overwrite) and listing your old pictures also need read access to your own
-- folder. Others still see pictures only through their public link.
create policy "you list your own avatars"
  on storage.objects for select to authenticated
  using (bucket_id = 'avatars' and (storage.foldername(name))[1] = auth.uid()::text);
